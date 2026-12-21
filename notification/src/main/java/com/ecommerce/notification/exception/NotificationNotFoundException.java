package com.ecommerce.notification.exception;

public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException(String notificationId) {
        super("Notification " + notificationId + " was not found");
    }
}
