package com.studyflow.AI.controller;

import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.service.ChatService;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/chat")
public class ChatController {

    private final ChatService service;

    @PostMapping("/{sessionId}/messages")
    public ChatMessageResponse sendMessage(
            @PathVariable Long sessionId,
            @RequestBody SendMessageRequest dto
    ) {
        return service.sendMessage(
                sessionId,
                dto
        );
    }
}
