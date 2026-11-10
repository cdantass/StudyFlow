package com.studyflow.AI.service;

import com.studyflow.AI.chat.ChatMessage;
import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.entity.ChatSession;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.ChatMessageRepository;
import com.studyflow.AI.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final int HISTORY_LIMIT = 10;
    private static final int MAX_CONTEXT_CHARS = 8_000;

    private final ChatMessageRepository messageRepository;
    private final ChatSessionRepository sessionRepository;
    private final OllamaService ollamaService;
    private final SemanticSearchService semanticSearchService;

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

        if (dto.message() == null || dto.message().isBlank()) {
            throw new IllegalArgumentException(
                    "Message cannot be empty"
            );
        }

        List<ChatMessage> history =
                messageRepository.findAllBySessionId(sessionId)
                        .stream()
                        .sorted(
                                Comparator.comparing(
                                        ChatMessage::getId
                                )
                        )
                        .toList();

        if (history.size() > HISTORY_LIMIT) {

            history =
                    history.subList(
                            history.size() - HISTORY_LIMIT,
                            history.size()
                    );
        }

        ChatMessage userMessage =
                new ChatMessage(
                        session,
                        "USER",
                        dto.message()
                );

        messageRepository.save(userMessage);

        String answer =
                ollamaService.generate(
                        buildPrompt(
                                session,
                                history,
                                dto.message()
                        )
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

    private String buildPrompt(
            ChatSession session,
            List<ChatMessage> history,
            String message
    ) {

        String context = "";

        if (session.getSubject() != null) {

            List<MaterialChunk> chunks =
                    semanticSearchService.searchBySubject(
                            session.getSubject().getId(),
                            message
                    );

            context =
                    ContextLimiter.truncate(
                            chunks.stream()
                                    .map(
                                            MaterialChunk::getContent
                                    )
                                    .collect(
                                            Collectors.joining(
                                                    "\n\n"
                                            )
                                    ),
                            MAX_CONTEXT_CHARS
                    );
        }

        String conversation =
                history.stream()
                        .map(
                                m ->
                                        m.getRole()
                                                + ": "
                                                + m.getContent()
                        )
                        .collect(
                                Collectors.joining("\n")
                        );

        return """
                Você é um tutor. Responda em português, de forma clara.
                Quando houver CONTEXTO, use-o como base principal.
                Se a resposta não estiver no contexto, diga isso.

                CONTEXTO:

                %s

                HISTÓRICO:

                %s

                USER: %s
                ASSISTANT:
                """
                .formatted(
                        context,
                        conversation,
                        message
                );
    }
}