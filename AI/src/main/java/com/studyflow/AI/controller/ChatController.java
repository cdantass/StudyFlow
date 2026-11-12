package com.studyflow.AI.controller;

import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/chat")
public class ChatController {

    private final ChatService service;

    @PostMapping("/{sessionId}/messages")
    public ChatMessageResponse sendMessage(
            @PathVariable Long sessionId,
            @Valid @RequestBody SendMessageRequest request
    )

    {

        return service.sendMessage(
                sessionId,
                request
        );
    }
    @GetMapping("/sessions/{sessionId}/messages")
    public List<ChatMessageResponse> findMessages(
            @PathVariable Long sessionId
    ) {

        return service.findMessages(
                sessionId
        );
    }
}