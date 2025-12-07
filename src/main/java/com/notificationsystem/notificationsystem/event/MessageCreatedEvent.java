package com.notificationsystem.notificationsystem.event;

import com.notificationsystem.notificationsystem.dto.MessageResponse;

public record MessageCreatedEvent(MessageResponse message) { }


