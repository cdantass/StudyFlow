package com.studyflow.AI.service;

import com.studyflow.AI.dto.study.CreateReportRequest;
import com.studyflow.AI.dto.study.ReportResponse;
import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.QuestionReport;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.ReportReason;
import com.studyflow.AI.entity.enums.ReportStatus;
import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.QuestionReportRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private QuestionReportRepository questionReportRepository;

    @Mock
    private AttemptQuestionRepository attemptQuestionRepository;

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private ReportService service;

    @BeforeEach
    void setUp() {

        User user = new User(1L, "Student", "student@test.com", "password", true);

        lenient().when(currentUserService.getCurrentUser()).thenReturn(user);
    }

    @Test
    @DisplayName("Motivo OTHER exige comentário")
    void shouldRequireCommentForOther() {

        assertThatThrownBy(() -> service.create(5L, new CreateReportRequest(ReportReason.OTHER, "  ", null)))
                .isInstanceOf(IllegalArgumentException.class);

        verify(questionReportRepository, never()).save(any());
    }

    @Test
    @DisplayName("Não contesta questão que o aluno nunca viu")
    void shouldRejectQuestionNeverSeen() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(5L, new CreateReportRequest(ReportReason.WRONG_DIFFICULTY, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Tentativa de outro aluno devolve 404")
    void shouldRejectAttemptOfAnotherStudent() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(true);
        when(attemptRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(5L, new CreateReportRequest(ReportReason.WRONG_DIFFICULTY, null, 99L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Não abre segunda contestação para a mesma questão")
    void shouldRejectSecondOpenReport() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(true);
        when(questionReportRepository.existsByUserIdAndQuestionIdAndStatusIn(any(), any(), anyCollection()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(5L, new CreateReportRequest(ReportReason.INCORRECT_ANSWER_KEY, null, null)))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("REPORT_ALREADY_OPEN"));

        verify(questionReportRepository, never()).save(any());
    }

    @Test
    @DisplayName("Abre a contestação com status OPEN e comentário normalizado")
    void shouldCreateReport() {

        Question question = new Question();
        question.setId(5L);

        Attempt attempt = new Attempt();
        attempt.setId(7L);

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(true);
        when(attemptRepository.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(attempt));
        when(attemptQuestionRepository.existsByAttemptIdAndQuestionId(7L, 5L)).thenReturn(true);
        when(questionReportRepository.existsByUserIdAndQuestionIdAndStatusIn(any(), any(), anyCollection()))
                .thenReturn(false);
        when(questionRepository.getReferenceById(5L)).thenReturn(question);
        when(questionReportRepository.save(any(QuestionReport.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReportResponse response = service.create(
                5L,
                new CreateReportRequest(ReportReason.INCORRECT_ANSWER_KEY, "  Gabarito parece errado  ", 7L)
        );

        ArgumentCaptor<QuestionReport> captor = ArgumentCaptor.forClass(QuestionReport.class);

        verify(questionReportRepository).save(captor.capture());

        assertThat(captor.getValue().getAttemptId()).isEqualTo(7L);
        assertThat(captor.getValue().getComment()).isEqualTo("Gabarito parece errado");
        assertThat(response.status()).isEqualTo(ReportStatus.OPEN);
        assertThat(response.questionId()).isEqualTo(5L);
    }
}