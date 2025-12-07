package com.notificationsystem.notificationsystem.service;

import com.notificationsystem.notificationsystem.dto.NotificationRequest;
import com.notificationsystem.notificationsystem.dto.NotificationResponse;
import com.notificationsystem.notificationsystem.event.NotificationBatchCreatedEvent;
import com.notificationsystem.notificationsystem.event.NotificationUpdatedEvent;
import com.notificationsystem.notificationsystem.mapper.NotificationMapper;
import com.notificationsystem.notificationsystem.model.NotificationTemplate;
import com.notificationsystem.notificationsystem.model.UserNotification;
import com.notificationsystem.notificationsystem.model.NotificationType;
import com.notificationsystem.notificationsystem.repository.UserNotificationRepository;
import com.notificationsystem.notificationsystem.repository.NotificationTemplateRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final UserNotificationRepository notificationRepository;
    private final NotificationTemplateRepository notificationTemplateRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificationMapper notificationMapper;

    @Transactional
    public NotificationResponse createNotification(NotificationRequest request) {
        validateNotificationRequest(request);
        List<String> userIds = request.getUserIds();
        if (userIds == null || userIds.isEmpty()) {
            throw new IllegalArgumentException("userIds list is required and cannot be empty");
        }
        List<String> validUserIds = validateAndProcessUserIds(userIds);
        if (validUserIds.isEmpty()) {
            throw new IllegalArgumentException("At least one valid UUID is required in userIds list");
        }
        List<NotificationResponse> responses = createNotificationsForMultipleUsers(
                validUserIds,
                request.getTitle(),
                request.getMessage(),
                request.getType()
        );
        if (responses.isEmpty()) {
            throw new IllegalStateException("Failed to create notifications - no responses generated");
        }
        return responses.get(0);
    }

    @Transactional
    public List<NotificationResponse> createNotificationsForMultipleUsers(List<String> userIds, String title, 
                                                                           String message, NotificationType type) {
        List<String> validUserIds = validateAndProcessUserIds(userIds);
        if (validUserIds.isEmpty()) {
            log.warn("No valid user IDs provided for notification");
            return new ArrayList<>();
        }
        validateNotificationContent(title, message);
        List<NotificationResponse> responses = new ArrayList<>(validUserIds.size());
        List<UserNotification> buffer = new ArrayList<>();
        final int batchSize = 500;
        // Create template once
        NotificationTemplate template = new NotificationTemplate();
        template.setTitle(title);
        template.setMessage(message);
        template.setType(type);
        template = notificationTemplateRepository.saveAndFlush(template);
        for (String userId : validUserIds) {
            UserNotification un = new UserNotification();
            un.setUserId(userId);
            un.setTemplate(template);
            buffer.add(un);
            if (buffer.size() >= batchSize) {
                List<UserNotification> savedChunk = notificationRepository.saveAll(buffer);
                for (UserNotification n : savedChunk) {
                    responses.add(notificationMapper.toResponse(n));
                }
                buffer.clear();
            }
        }
        if (!buffer.isEmpty()) {
            List<UserNotification> savedChunk = notificationRepository.saveAll(buffer);
            for (UserNotification n : savedChunk) {
                responses.add(notificationMapper.toResponse(n));
            }
            buffer.clear();
        }
        eventPublisher.publishEvent(new NotificationBatchCreatedEvent(responses));
        log.debug("Created notifications for {} users", validUserIds.size());
        return responses;
    }

    private void validateNotificationRequest(NotificationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Notification request cannot be null");
        }
        validateNotificationContent(request.getTitle(), request.getMessage());
        if (request.getType() == null) {
            throw new IllegalArgumentException("Notification type is required");
        }
    }

    private void validateNotificationContent(String title, String message) {
        if (!StringUtils.hasText(title)) {
            throw new IllegalArgumentException("Notification title is required");
        }
        if (!StringUtils.hasText(message)) {
            throw new IllegalArgumentException("Notification message is required");
        }
        if (title.length() > 255) {
            throw new IllegalArgumentException("Notification title exceeds maximum length of 255 characters");
        }
        if (message.length() > 1000) {
            throw new IllegalArgumentException("Notification message exceeds maximum length of 1000 characters");
        }
    }

    private List<String> validateAndProcessUserIds(List<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> validUserIds = userIds.stream()
                .filter(StringUtils::hasText)
                .distinct()
                .collect(Collectors.toList());
        return validUserIds;
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByUserId(String userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(notificationMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId) {
        UserNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("Notification not found with id: " + notificationId));
        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }
        NotificationResponse response = notificationMapper.toResponse(notification);
        eventPublisher.publishEvent(new NotificationUpdatedEvent(response));
        return response;
    }

    @Transactional
    public void markAllAsRead(String userId) {
        List<UserNotification> unreadNotifications = notificationRepository.findByUserIdAndReadFalse(userId);
        if (!unreadNotifications.isEmpty()) {
            unreadNotifications.forEach(n -> n.setRead(true));
            notificationRepository.saveAll(unreadNotifications);
        }
    }

    @Transactional
    public void deleteNotification(Long notificationId) {
        notificationRepository.deleteById(notificationId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(String userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }
}

