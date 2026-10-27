package com.studyflow.AI.service;

import com.studyflow.AI.chat.ChatMessage;
import com.studyflow.AI.chat.ChatSession;
import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.repository.ChatMessageRepository;
import com.studyflow.AI.repository.ChatSessionRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository messageRepository;
    private final ChatSessionRepository sessionRepository;
    private final OllamaService ollamaService;

    @Transactional
    public ChatMessageResponse sendMessage(
            Long sessionId,
            SendMessageRequest dto
    ) {

        ChatSession session =
                sessionRepository.findById(sessionId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Session not found"
                                )
                        );

        ChatMessage userMessage =
                new ChatMessage(
                        session,
                        "USER",
                        dto.message()
                );

        messageRepository.save(userMessage);

        String answer =
                ollamaService.generate(
                        dto.message()
                );

        ChatMessage assistantMessage =
                new ChatMessage(
                        session,
                        "ASSISTANT",
                        answer
                );

        messageRepository.save(
                assistantMessage
        );

        return new ChatMessageResponse(
                assistantMessage.getId(),
                assistantMessage.getRole(),
                assistantMessage.getContent()
        );
    }
}
