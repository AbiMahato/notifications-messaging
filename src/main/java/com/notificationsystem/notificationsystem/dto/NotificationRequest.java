package com.notificationsystem.notificationsystem.dto;

import com.notificationsystem.notificationsystem.model.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {
    private List<String> userIds;
    
    private String title;
    
    private String message;
    
    private NotificationType type;
}

