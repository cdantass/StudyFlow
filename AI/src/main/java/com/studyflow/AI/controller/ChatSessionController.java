package com.studyflow.AI.controller;

import com.studyflow.AI.dto.chat.CreateChatSessionRequest;
import com.studyflow.AI.dto.chat.CreateChatSessionResponse;
import com.studyflow.AI.service.ChatSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/chat/sessions")
public class ChatSessionController {

    private final ChatSessionService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateChatSessionResponse create(
            @Valid @RequestBody CreateChatSessionRequest request
    ) {

        return service.create(
                request.subjectId()
        );
    }
}