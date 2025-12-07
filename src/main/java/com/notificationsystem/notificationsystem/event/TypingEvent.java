package com.notificationsystem.notificationsystem.event;

public record TypingEvent(String senderId, String receiverId, boolean typing) { }


