package com.ecommerce.notification.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.ecommerce.notification.dto.NotificationResponse;
import com.ecommerce.notification.dto.InterServiceNotificationEvent;
import com.ecommerce.notification.dto.OrderCreatedEvent;
import com.ecommerce.notification.entity.Notification;
import com.ecommerce.notification.entity.NotificationChannel;
import com.ecommerce.notification.entity.NotificationStatus;
import com.ecommerce.notification.entity.NotificationTemplate;
import com.ecommerce.notification.exception.NotificationDeliveryException;
import com.ecommerce.notification.exception.NotificationNotFoundException;
import com.ecommerce.notification.repository.NotificationRepository;
import com.ecommerce.notification.repository.NotificationTemplateRepository;

@Service
public class NotificationService {

    private static final String ORDER_CREATED = "ORDER_CREATED";

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final EmailService emailService;
    private final SmsService smsService;

    public NotificationService(
            NotificationRepository notificationRepository,
            NotificationTemplateRepository templateRepository,
            EmailService emailService,
            SmsService smsService) {
        this.notificationRepository = notificationRepository;
        this.templateRepository = templateRepository;
        this.emailService = emailService;
        this.smsService = smsService;
    }

    public List<NotificationResponse> getNotifications(Long customerId) {
        return notificationRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public List<NotificationResponse> getNotifications(UUID customerId) {
        return notificationRepository.findAllByCustomerReferenceOrderByCreatedAtDesc(customerId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public NotificationResponse markAsRead(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
        if (!Boolean.TRUE.equals(notification.getRead())) {
            notification.setRead(true);
            notification.setReadAt(LocalDateTime.now());
            notification = notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    public void consumeOrderCreatedEvent(OrderCreatedEvent event) {
        validateEvent(event);
        boolean hasDeliveryRecipient = false;
        if (hasText(event.customerEmail())) {
            deliver(event, NotificationChannel.EMAIL, event.customerEmail());
            hasDeliveryRecipient = true;
        }
        if (hasText(event.customerPhone())) {
            deliver(event, NotificationChannel.SMS, event.customerPhone());
            hasDeliveryRecipient = true;
        }
        if (!hasDeliveryRecipient) {
            throw new IllegalArgumentException("Order-created event must include an email or phone recipient");
        }
    }

    public void consumeNotificationEvent(InterServiceNotificationEvent event) {
        if (event == null || !hasText(event.eventId()) || !hasText(event.eventType())
                || event.orderId() == null || event.customerId() == null || !hasText(event.message())) {
            throw new IllegalArgumentException(
                    "Notification event requires eventId, eventType, orderId, customerId, and message");
        }
        boolean hasDeliveryRecipient = false;
        if (hasText(event.customerEmail())) {
            deliver(event, NotificationChannel.EMAIL, event.customerEmail());
            hasDeliveryRecipient = true;
        }
        if (hasText(event.customerPhone())) {
            deliver(event, NotificationChannel.SMS, event.customerPhone());
            hasDeliveryRecipient = true;
        }
        if (!hasDeliveryRecipient) {
            throw new IllegalArgumentException("Notification event must include an email or phone recipient");
        }
    }

    private void deliver(
            InterServiceNotificationEvent event,
            NotificationChannel channel,
            String recipient) {
        String deliveryKey = event.eventId() + ":" + channel.name();
        Notification notification = notificationRepository.findByDeliveryKey(deliveryKey)
                .orElseGet(() -> newNotification(event, channel, recipient, deliveryKey));
        if (notification.getNotificationStatus() == NotificationStatus.SENT) {
            return;
        }

        Optional<NotificationTemplate> template = templateRepository
                .findFirstByEventTypeAndChannelAndActiveTrue(event.eventType(), channel);
        notification.setEventType(event.eventType());
        notification.setChannel(channel);
        notification.setRecipient(recipient);
        notification.setCustomerReference(event.customerId());
        notification.setDeliveryKey(deliveryKey);
        notification.setSubject(template.map(NotificationTemplate::getSubjectTemplate)
                .filter(NotificationService::hasText)
                .map(value -> render(value, event))
                .orElseGet(() -> hasText(event.subject()) ? event.subject() : event.eventType()));
        notification.setMessage(template.map(NotificationTemplate::getBodyTemplate)
                .filter(NotificationService::hasText)
                .map(value -> render(value, event))
                .orElse(event.message()));
        notification.setNotificationStatus(NotificationStatus.PROCESSING);
        notification.setLastError(null);
        notificationRepository.save(notification);

        try {
            if (channel == NotificationChannel.EMAIL) {
                emailService.send(recipient, notification.getSubject(), notification.getMessage());
            } else if (channel == NotificationChannel.SMS) {
                smsService.send(recipient, notification.getMessage());
            } else {
                throw new NotificationDeliveryException("Unsupported notification channel: " + channel);
            }
        } catch (NotificationDeliveryException exception) {
            notification.setNotificationStatus(NotificationStatus.FAILED);
            notification.setRetryCount((notification.getRetryCount() == null ? 0 : notification.getRetryCount()) + 1);
            notification.setLastError(exception.getMessage());
            notificationRepository.save(notification);
            throw exception;
        }

        notification.setNotificationStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
        notification.setRetryCount(notification.getRetryCount() == null ? 0 : notification.getRetryCount());
        notificationRepository.save(notification);
    }

    private Notification newNotification(
            InterServiceNotificationEvent event,
            NotificationChannel channel,
            String recipient,
            String deliveryKey) {
        Notification notification = new Notification();
        notification.setCustomerReference(event.customerId());
        notification.setEventType(event.eventType());
        notification.setChannel(channel);
        notification.setRecipient(recipient);
        notification.setDeliveryKey(deliveryKey);
        notification.setNotificationStatus(NotificationStatus.PENDING);
        notification.setRetryCount(0);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        return notification;
    }

    private void deliver(OrderCreatedEvent event, NotificationChannel channel, String recipient) {
        String deliveryKey = event.eventId() + ":" + channel.name();
        Notification notification = notificationRepository.findByDeliveryKey(deliveryKey)
                .orElseGet(() -> newNotification(event, channel, recipient, deliveryKey));
        if (notification.getNotificationStatus() == NotificationStatus.SENT) {
            return;
        }

        Optional<NotificationTemplate> template = templateRepository
                .findFirstByEventTypeAndChannelAndActiveTrue(ORDER_CREATED, channel);
        notification.setEventType(ORDER_CREATED);
        notification.setChannel(channel);
        notification.setRecipient(recipient);
        notification.setCustomerId(event.customerId());
        notification.setDeliveryKey(deliveryKey);
        notification.setSubject(resolveSubject(template, event));
        notification.setMessage(template.map(NotificationTemplate::getBodyTemplate).orElse(null));
        notification.setNotificationStatus(NotificationStatus.PROCESSING);
        notification.setLastError(null);
        notificationRepository.save(notification);

        try {
            NotificationTemplate activeTemplate = template.orElseThrow(
                    () -> new NotificationDeliveryException(
                            "No active ORDER_CREATED template for " + channel));
            String body = render(activeTemplate.getBodyTemplate(), event);
            notification.setMessage(body);
            notificationRepository.save(notification);
            if (channel == NotificationChannel.EMAIL) {
                emailService.send(recipient, notification.getSubject(), body);
            } else if (channel == NotificationChannel.SMS) {
                smsService.send(recipient, body);
            } else {
                throw new NotificationDeliveryException("Unsupported notification channel: " + channel);
            }
        } catch (NotificationDeliveryException exception) {
            notification.setNotificationStatus(NotificationStatus.FAILED);
            notification.setRetryCount((notification.getRetryCount() == null ? 0 : notification.getRetryCount()) + 1);
            notification.setLastError(exception.getMessage());
            notificationRepository.save(notification);
            throw exception;
        }

        notification.setNotificationStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
        notification.setRetryCount(notification.getRetryCount() == null ? 0 : notification.getRetryCount());
        notificationRepository.save(notification);
    }

    private Notification newNotification(
            OrderCreatedEvent event,
            NotificationChannel channel,
            String recipient,
            String deliveryKey) {
        Notification notification = new Notification();
        notification.setCustomerId(event.customerId());
        notification.setEventType(ORDER_CREATED);
        notification.setChannel(channel);
        notification.setRecipient(recipient);
        notification.setDeliveryKey(deliveryKey);
        notification.setNotificationStatus(NotificationStatus.PENDING);
        notification.setRetryCount(0);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        return notification;
    }

    private String resolveSubject(Optional<NotificationTemplate> template, OrderCreatedEvent event) {
        String subject = template.map(NotificationTemplate::getSubjectTemplate)
                .filter(NotificationService::hasText)
                .orElse("Order confirmation " + event.orderNumber());
        return render(subject, event);
    }

    private String render(String template, OrderCreatedEvent event) {
        if (template == null || template.isBlank()) {
            throw new NotificationDeliveryException("Notification template body is empty");
        }
        return template
                .replace("{{orderId}}", String.valueOf(event.orderId()))
                .replace("{{orderNumber}}", event.orderNumber() == null ? "" : event.orderNumber())
                .replace("{{customerId}}", String.valueOf(event.customerId()))
                .replace("{{totalAmount}}", event.totalAmount() == null ? "" : event.totalAmount().toPlainString())
                .replace("{{currency}}", event.currency() == null ? "" : event.currency());
    }

    private String render(String template, InterServiceNotificationEvent event) {
        if (template == null || template.isBlank()) {
            throw new NotificationDeliveryException("Notification template body is empty");
        }
        return template
                .replace("{{orderId}}", String.valueOf(event.orderId()))
                .replace("{{customerId}}", String.valueOf(event.customerId()))
                .replace("{{eventType}}", event.eventType())
                .replace("{{message}}", event.message());
    }

    private void validateEvent(OrderCreatedEvent event) {
        if (event == null || !hasText(event.eventId()) || event.orderId() == null || event.customerId() == null) {
            throw new IllegalArgumentException("Order-created event requires eventId, orderId, and customerId");
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
