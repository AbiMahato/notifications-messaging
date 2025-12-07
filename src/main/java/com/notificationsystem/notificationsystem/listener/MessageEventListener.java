package com.notificationsystem.notificationsystem.listener;

import com.notificationsystem.notificationsystem.event.MessageCreatedEvent;
import com.notificationsystem.notificationsystem.event.TypingEvent;
import com.notificationsystem.notificationsystem.service.WebSocketNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MessageEventListener {

    private final WebSocketNotificationService webSocketNotificationService;

    @Async
    @EventListener
    public void handleMessageCreated(MessageCreatedEvent event) {
        var msg = event.message();
        log.debug("Message created event: {} -> {}", msg.getSenderId(), msg.getReceiverId());
        // deliver to receiver
        webSocketNotificationService.sendChatMessageToUser(msg.getReceiverId(), msg);
        // also deliver to sender to confirm echo/update
        webSocketNotificationService.sendChatMessageToUser(msg.getSenderId(), msg);
    }

    @Async
    @EventListener
    public void handleTyping(TypingEvent event) {
        webSocketNotificationService.sendTypingToUser(event.receiverId(), event);
    }
}


