package com.studyflow.AI.service;

import com.studyflow.AI.dto.chat.CreateChatSessionResponse;
import com.studyflow.AI.entity.ChatSession;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.repository.ChatSessionRepository;
import com.studyflow.AI.service.SubjectOwnershipService;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ChatSessionService {

    private final ChatSessionRepository chatSessionRepository;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.chat.session.create",
            contextualName = "create-chat-session"
    )
    public CreateChatSessionResponse create(
            Long subjectId
    ) {

        Subject subject =
                ownershipService.validateOwner(
                        subjectId
                );

        ChatSession session =
                new ChatSession(
                        subject
                );

        chatSessionRepository.save(
                session
        );

        return new CreateChatSessionResponse(
                session.getId(),
                subject.getId()
        );
    }
}