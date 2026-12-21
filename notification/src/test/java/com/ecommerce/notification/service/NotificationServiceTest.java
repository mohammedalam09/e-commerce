package com.ecommerce.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecommerce.notification.dto.OrderCreatedEvent;
import com.ecommerce.notification.entity.Notification;
import com.ecommerce.notification.entity.NotificationChannel;
import com.ecommerce.notification.entity.NotificationStatus;
import com.ecommerce.notification.entity.NotificationTemplate;
import com.ecommerce.notification.repository.NotificationRepository;
import com.ecommerce.notification.repository.NotificationTemplateRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationTemplateRepository templateRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private SmsService smsService;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void rendersTemplateAndStoresSuccessfulEmailDelivery() {
        NotificationTemplate template = new NotificationTemplate();
        template.setSubjectTemplate("Order {{orderNumber}} received");
        template.setBodyTemplate("Hello {{customerId}}, order {{orderId}} totals {{totalAmount}} {{currency}}.");
        when(notificationRepository.findByDeliveryKey("event-1:EMAIL")).thenReturn(Optional.empty());
        when(templateRepository.findFirstByEventTypeAndChannelAndActiveTrue(
                "ORDER_CREATED", NotificationChannel.EMAIL)).thenReturn(Optional.of(template));
        when(notificationRepository.save(any(Notification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        notificationService.consumeOrderCreatedEvent(new OrderCreatedEvent(
                "event-1",
                42L,
                "ORD-42",
                7L,
                "customer@example.com",
                null,
                new BigDecimal("19.95"),
                "USD"));

        verify(emailService).send(
                "customer@example.com",
                "Order ORD-42 received",
                "Hello 7, order 42 totals 19.95 USD.");
        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, org.mockito.Mockito.atLeastOnce()).save(saved.capture());
        Notification finalNotification = saved.getAllValues().getLast();
        assertEquals(NotificationStatus.SENT, finalNotification.getNotificationStatus());
        assertTrue(finalNotification.getSentAt() != null);
        assertEquals(0, finalNotification.getRetryCount());
        verify(smsService, never()).send(any(), any());
    }

    @Test
    void marksNotificationAsReadOnlyOnce() {
        Notification notification = new Notification();
        notification.setId("notification-1");
        notification.setRead(false);
        when(notificationRepository.findById("notification-1")).thenReturn(Optional.of(notification));
        when(notificationRepository.save(notification)).thenReturn(notification);

        notificationService.markAsRead("notification-1");

        assertTrue(notification.getRead());
        assertTrue(notification.getReadAt() != null);
    }
}
