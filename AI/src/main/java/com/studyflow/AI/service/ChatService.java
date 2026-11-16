package com.studyflow.AI.service;

import com.studyflow.AI.chat.ChatMessage;
import com.studyflow.AI.dto.chat.ChatMessageResponse;
import com.studyflow.AI.dto.chat.SendMessageRequest;
import com.studyflow.AI.entity.ChatSession;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.ChatMessageRepository;
import com.studyflow.AI.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import io.micrometer.observation.annotation.Observed;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private static final int MAX_CONTEXT_CHARS = 8_000;

    private final SubjectOwnershipService ownershipService;
    private final ChatMessageRepository messageRepository;
    private final ChatSessionRepository sessionRepository;
    private final OllamaService ollamaService;
    private final SemanticSearchService semanticSearchService;

    @Observed(
            name = "studyflow.chat.message",
            contextualName = "chat-message"
    )
    public ChatMessageResponse sendMessage(
            Long sessionId,
            SendMessageRequest dto
    ) {

        ChatSession session =
                sessionRepository.findById(sessionId)
                        .orElseThrow(() -> new NotFoundException("Session not found"));

        // Antes faltava: qualquer usuário autenticado podia escrever na sessão de outro.
        ownershipService.validateOwner(session.getSubject().getId());

        if (dto.message() == null || dto.message().isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty");
        }

        // Só as 10 últimas mensagens, em vez de carregar o chat inteiro.
        List<ChatMessage> history =
                new ArrayList<>(messageRepository.findTop10BySessionIdOrderByIdDesc(sessionId));
        Collections.reverse(history);

        ChatMessage userMessage = new ChatMessage(session, "USER", dto.message());

        String answer =
                ollamaService.generate(
                        buildPrompt(session, history, dto.message())
                );

        // Salva o par só depois que a IA respondeu; se o Ollama falhar,
        // não sobra uma mensagem de usuário "órfã" no histórico.
        messageRepository.save(userMessage);

        ChatMessage assistantMessage = new ChatMessage(session, "ASSISTANT", answer);

        messageRepository.save(assistantMessage);

        return new ChatMessageResponse(
                assistantMessage.getId(),
                assistantMessage.getRole(),
                assistantMessage.getContent()
        );
    }

    public List<ChatMessageResponse> findMessages(Long sessionId) {

        ChatSession session =
                sessionRepository.findById(sessionId)
                        .orElseThrow(() -> new NotFoundException("Session not found"));

        ownershipService.validateOwner(session.getSubject().getId());

        return messageRepository
                .findAllBySessionIdOrderByIdAsc(sessionId)
                .stream()
                .map(message ->
                        new ChatMessageResponse(
                                message.getId(),
                                message.getRole(),
                                message.getContent()
                        )
                )
                .toList();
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
                                    .map(MaterialChunk::getContent)
                                    .collect(Collectors.joining("\n\n")),
                            MAX_CONTEXT_CHARS
                    );
        }

        String conversation =
                history.stream()
                        .map(m -> m.getRole() + ": " + m.getContent())
                        .collect(Collectors.joining("\n"));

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
                .formatted(context, conversation, message);
    }
}