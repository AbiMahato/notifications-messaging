package com.notificationsystem.notificationsystem.service;

import com.notificationsystem.notificationsystem.dto.NotificationResponse;
import com.notificationsystem.notificationsystem.dto.MessageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public boolean sendNotificationToUser(String userId, NotificationResponse notification) {
        try {
            String destination = "/topic/notifications/" + userId;
            messagingTemplate.convertAndSend(destination, notification);
            log.debug("WebSocket notification sent to user: {}", userId);
            return true;
        } catch (Exception e) {
            log.warn("Failed to send WebSocket notification to user {}: {}", userId, e.getMessage());
            return false;
        }
    }

    public boolean sendChatMessageToUser(String userId, MessageResponse message) {
        try {
            String destination = "/topic/messages/" + userId;
            messagingTemplate.convertAndSend(destination, message);
            log.debug("WebSocket chat message sent to user: {}", userId);
            return true;
        } catch (Exception e) {
            log.warn("Failed to send chat message to user {}: {}", userId, e.getMessage());
            return false;
        }
    }

    public boolean sendTypingToUser(String userId, Object typingPayload) {
        try {
            String destination = "/topic/typing/" + userId;
            messagingTemplate.convertAndSend(destination, typingPayload);
            log.debug("WebSocket typing event sent to user: {}", userId);
            return true;
        } catch (Exception e) {
            log.warn("Failed to send typing event to user {}: {}", userId, e.getMessage());
            return false;
        }
    }
}

