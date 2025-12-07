package com.notificationsystem.notificationsystem.controller;

import com.notificationsystem.notificationsystem.dto.MessageRequest;
import com.notificationsystem.notificationsystem.dto.MessageResponse;
import com.notificationsystem.notificationsystem.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @PostMapping
    public ResponseEntity<MessageResponse> sendMessage(@RequestBody MessageRequest request) {
        MessageResponse response = messageService.sendMessage(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/conversation")
    public ResponseEntity<List<MessageResponse>> getConversation(
            @RequestParam String userA,
            @RequestParam String userB
    ) {
        return ResponseEntity.ok(messageService.getConversation(userA, userB));
    }
}


