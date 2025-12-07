package com.notificationsystem.notificationsystem.controller;

import com.notificationsystem.notificationsystem.event.TypingEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatTypingController {

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/typing")
    public void typing(TypingEvent event) {
        String destination = "/topic/typing/" + event.receiverId();
        messagingTemplate.convertAndSend(destination, event);
        log.debug("Typing event forwarded: {} -> {} : {}", event.senderId(), event.receiverId(), event.typing());
    }
}


