package com.notificationsystem.notificationsystem.event;

import com.notificationsystem.notificationsystem.dto.NotificationResponse;

import java.util.List;

public record NotificationBatchCreatedEvent(List<NotificationResponse> notifications) { }


