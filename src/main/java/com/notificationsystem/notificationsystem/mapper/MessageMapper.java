package com.notificationsystem.notificationsystem.mapper;

import com.notificationsystem.notificationsystem.dto.MessageRequest;
import com.notificationsystem.notificationsystem.dto.MessageResponse;
import com.notificationsystem.notificationsystem.model.Message;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface MessageMapper {
    Message toEntity(MessageRequest request);
    MessageResponse toResponse(Message message);
}


