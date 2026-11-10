
package com.studyflow.AI.service;

import com.studyflow.AI.entity.ChatSession;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.ChatSessionRepository;
import com.studyflow.AI.repository.SubjectRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatSessionServiceTest {

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private ChatSessionRepository chatSessionRepository;

    @InjectMocks
    private ChatSessionService service;

    @Test
    @DisplayName("ChatSessionService: cria e salva sessão vinculada à disciplina")
    void createsSession() {
        Subject subject = new Subject();
        subject.setId(12L);

        when(subjectRepository.findById(12L))
                .thenReturn(Optional.of(subject));

        when(chatSessionRepository.save(any(ChatSession.class)))
                .thenAnswer(invocation -> {
                    ChatSession saved = invocation.getArgument(0);
                    saved.setId(31L);
                    return saved;
                });

        var response = service.create(12L);

        assertThat(response.sessionId()).isEqualTo(31L);
        assertThat(response.subjectId()).isEqualTo(12L);

        ArgumentCaptor<ChatSession> captor =
                ArgumentCaptor.forClass(ChatSession.class);

        verify(chatSessionRepository).save(captor.capture());

        assertThat(captor.getValue().getSubject()).isSameAs(subject);
    }

    @Test
    @DisplayName("ChatSessionService: rejeita disciplina inexistente")
    void subjectNotFound() {
        when(subjectRepository.findById(404L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(404L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Subject not found");

        verify(chatSessionRepository, never()).save(any());
    }
}
