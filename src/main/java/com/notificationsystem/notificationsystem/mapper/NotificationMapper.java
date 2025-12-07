package com.notificationsystem.notificationsystem.mapper;

import com.notificationsystem.notificationsystem.dto.NotificationResponse;
import com.notificationsystem.notificationsystem.model.UserNotification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface NotificationMapper {
    @Mapping(source = "id", target = "id")
    @Mapping(source = "userId", target = "userId")
    @Mapping(source = "read", target = "read")
    @Mapping(source = "createdAt", target = "createdAt")
    @Mapping(source = "template.title", target = "title")
    @Mapping(source = "template.message", target = "message")
    @Mapping(source = "template.type", target = "type")
    NotificationResponse toResponse(UserNotification notification);
}


