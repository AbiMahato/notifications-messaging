package com.notificationsystem.notificationsystem.service;

import com.notificationsystem.notificationsystem.dto.MessageRequest;
import com.notificationsystem.notificationsystem.dto.MessageResponse;
import com.notificationsystem.notificationsystem.event.MessageCreatedEvent;
import com.notificationsystem.notificationsystem.mapper.MessageMapper;
import com.notificationsystem.notificationsystem.model.Message;
import com.notificationsystem.notificationsystem.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageService {

    private final MessageRepository messageRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final MessageMapper messageMapper;

    @Transactional
    public MessageResponse
    sendMessage(MessageRequest request) {
        validate(request);
        Message message = messageMapper.toEntity(request);
        Message saved = messageRepository.save(message);
        MessageResponse response = messageMapper.toResponse(saved);
        eventPublisher.publishEvent(new MessageCreatedEvent(response));
        return response;
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getConversation(String userA, String userB) {
        List<Message> messages = messageRepository
                .findBySenderIdAndReceiverIdOrSenderIdAndReceiverIdOrderByCreatedAtAsc(
                        userA, userB, userB, userA
                );
        return messages.stream().map(messageMapper::toResponse).collect(Collectors.toList());
    }

    private void validate(MessageRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Message request cannot be null");
        }
        if (!StringUtils.hasText(request.getSenderId())) {
            throw new IllegalArgumentException("senderId is required");
        }
        if (!StringUtils.hasText(request.getReceiverId())) {
            throw new IllegalArgumentException("receiverId is required");
        }
        if (!StringUtils.hasText(request.getContent())) {
            throw new IllegalArgumentException("content is required");
        }
        if (request.getContent().length() > 2000) {
            throw new IllegalArgumentException("content exceeds 2000 characters");
        }
    }
}


