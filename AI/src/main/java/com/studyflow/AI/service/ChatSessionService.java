
package com.studyflow.AI.service;

import com.studyflow.AI.dto.chat.CreateChatSessionResponse;
import com.studyflow.AI.entity.ChatSession;
import com.studyflow.AI.dto.chat.ChatSessionResponse;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.ChatSessionRepository;
import com.studyflow.AI.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ChatSessionService {

    private final SubjectRepository subjectRepository;
    private final ChatSessionRepository chatSessionRepository;

    @Transactional
    public CreateChatSessionResponse create(
            Long subjectId
    ) {

        Subject subject =
                subjectRepository.findById(subjectId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Subject not found"
                                )
                        );

        ChatSession session =
                new ChatSession(subject);

        chatSessionRepository.save(session);

        return new CreateChatSessionResponse(
                session.getId(),
                subject.getId()
        );
    }
}
