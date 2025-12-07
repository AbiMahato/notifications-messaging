package com.notificationsystem.notificationsystem.event;

import com.notificationsystem.notificationsystem.dto.NotificationResponse;

public record NotificationUpdatedEvent(NotificationResponse notification) { }

