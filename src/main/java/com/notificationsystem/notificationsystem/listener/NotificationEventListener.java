package com.notificationsystem.notificationsystem.listener;

import com.notificationsystem.notificationsystem.event.NotificationBatchCreatedEvent;
import com.notificationsystem.notificationsystem.event.NotificationUpdatedEvent;
import com.notificationsystem.notificationsystem.service.WebSocketNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final WebSocketNotificationService webSocketNotificationService;

    @Async
    @EventListener
    public void handleNotificationBatchCreated(NotificationBatchCreatedEvent event) {
        if (event.notifications() == null || event.notifications().isEmpty()) {
            return;
        }
        log.debug("Notification batch created event received: size={}", event.notifications().size());
        for (var n : event.notifications()) {
            webSocketNotificationService.sendNotificationToUser(n.getUserId(), n);
        }
    }

    @Async
    @EventListener
    public void handleNotificationUpdated(NotificationUpdatedEvent event) {
        log.debug("Notification updated event received: {}", event.notification().getId());
        webSocketNotificationService.sendNotificationToUser(
                event.notification().getUserId(),
                event.notification()
        );
    }
}

