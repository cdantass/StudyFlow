package com.studyflow.AI.controller;

import com.studyflow.AI.dto.chat.ChatSessionResponse;
import com.studyflow.AI.dto.chat.CreateChatSessionRequest;
import com.studyflow.AI.dto.chat.CreateChatSessionResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.service.ChatService;
import com.studyflow.AI.service.ChatSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/chat")
public class ChatController {

    private final ChatService service;
    private final ChatSessionService chatSessionService;

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateChatSessionResponse createSession(@Valid @RequestBody CreateChatSessionRequest request) {
        return chatSessionService.create(request.subjectId());
    }

    @PostMapping("/{sessionId}/messages")
    public ChatSessionResponse sendMessage(
            @PathVariable Long sessionId,
            @Valid @RequestBody SendMessageRequest dto
    ) {
        return service.sendMessage(sessionId, dto);
    }
}
