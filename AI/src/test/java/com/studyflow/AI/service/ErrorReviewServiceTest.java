package com.studyflow.AI.service;

import com.studyflow.AI.dto.study.QuestionFeedbackResponse;
import com.studyflow.AI.dto.study.ReviewItemResponse;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.QuestionAlternative;
import com.studyflow.AI.entity.QuestionReview;
import com.studyflow.AI.entity.QuestionSolution;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.ReviewStatus;
import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.repository.QuestionReviewRepository;
import com.studyflow.AI.repository.QuestionSolutionRepository;
import com.studyflow.AI.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ErrorReviewServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private QuestionReviewRepository questionReviewRepository;

    @Mock
    private AttemptQuestionRepository attemptQuestionRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private QuestionSolutionRepository questionSolutionRepository;

    @Captor
    private ArgumentCaptor<List<QuestionReview>> reviewsCaptor;

    @InjectMocks
    private ErrorReviewService service;

    private User user;

    @BeforeEach
    void setUp() {

        user = new User(1L, "Student", "student@test.com", "password", true);

        lenient().when(currentUserService.getCurrentUser()).thenReturn(user);
    }

    @Test
    @DisplayName("Registra erro novo como PENDING e soma erro em questão já conhecida")
    void shouldRecordNewAndKnownWrongAnswers() {

        Instant now = Instant.now();

        Question fresh = question(1L);
        Question known = question(2L);

        QuestionReview existing = new QuestionReview();
        existing.setUser(user);
        existing.setQuestion(known);
        existing.setStatus(ReviewStatus.REVIEWED);
        existing.setWrongCount(1);
        existing.setFirstWrongAt(now.minusSeconds(86400));
        existing.setLastWrongAt(now.minusSeconds(86400));
        existing.setReviewedAt(now.minusSeconds(3600));

        when(questionReviewRepository.findByUserIdAndQuestionIdIn(eq(1L), anyCollection()))
                .thenReturn(List.of(existing));

        service.recordWrongAnswers(user, 7L, List.of(fresh, known), now);

        verify(questionReviewRepository).saveAll(reviewsCaptor.capture());

        QuestionReview created = reviewsCaptor.getValue().stream()
                .filter(review -> review.getQuestion().getId().equals(1L))
                .findFirst()
                .orElseThrow();

        assertThat(created.getStatus()).isEqualTo(ReviewStatus.PENDING);
        assertThat(created.getWrongCount()).isEqualTo(1);
        assertThat(created.getFirstWrongAt()).isEqualTo(now);
        assertThat(created.getLastAttemptId()).isEqualTo(7L);

        assertThat(existing.getStatus()).isEqualTo(ReviewStatus.PENDING);
        assertThat(existing.getWrongCount()).isEqualTo(2);
        assertThat(existing.getReviewedAt()).isNull();
        assertThat(existing.getLastWrongAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("Sem erros, não toca no banco")
    void shouldDoNothingWithoutWrongAnswers() {

        service.recordWrongAnswers(user, 7L, List.of(), Instant.now());

        verify(questionReviewRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Lista as pendentes por padrão")
    void shouldListPendingByDefault() {

        when(questionReviewRepository.findByUserIdAndStatusOrderByLastWrongAtDesc(
                eq(1L), eq(ReviewStatus.PENDING), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        assertThat(service.list(null, 0, 10).content()).isEmpty();
    }

    @Test
    @DisplayName("Marca como revisada")
    void shouldMarkReviewed() {

        QuestionReview review = new QuestionReview();
        review.setUser(user);
        review.setQuestion(question(1L));
        review.setStatus(ReviewStatus.PENDING);
        review.setWrongCount(2);

        when(questionReviewRepository.findByUserIdAndQuestionId(1L, 1L)).thenReturn(Optional.of(review));

        ReviewItemResponse response = service.markReviewed(1L);

        assertThat(review.getStatus()).isEqualTo(ReviewStatus.REVIEWED);
        assertThat(review.getReviewedAt()).isNotNull();
        assertThat(response.status()).isEqualTo(ReviewStatus.REVIEWED);

        verify(questionReviewRepository).save(review);
    }

    @Test
    @DisplayName("Revisão inexistente devolve 404")
    void shouldFailWhenReviewDoesNotExist() {

        when(questionReviewRepository.findByUserIdAndQuestionId(1L, 9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markReviewed(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Gabarito só aparece depois de finalizar a tentativa")
    void shouldNotRevealAnswerKeyBeforeFinishing() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionIdAndAttemptStatus(
                1L, 5L, AttemptStatus.FINISHED)).thenReturn(false);
        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.feedback(5L))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("QUESTION_NOT_REVEALED"));

        verify(questionRepository, never()).findWithAlternativesById(any());
    }

    @Test
    @DisplayName("Questão que o aluno nunca viu devolve 404")
    void shouldHideQuestionNeverSeen() {

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionIdAndAttemptStatus(
                1L, 5L, AttemptStatus.FINISHED)).thenReturn(false);
        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionId(1L, 5L)).thenReturn(false);

        assertThatThrownBy(() -> service.feedback(5L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Revela gabarito, explicações e resolução de questão finalizada")
    void shouldRevealFeedbackAfterFinishing() {

        Question question = question(5L);
        question.setCorrectLabel("B");

        QuestionAlternative alternative = new QuestionAlternative();
        alternative.setLabel("B");
        alternative.setText("Texto B");
        alternative.setExplanation("Porque sim");
        question.addAlternative(alternative);

        QuestionSolution solution = new QuestionSolution();
        solution.setSummary("Resumo");

        when(attemptQuestionRepository.existsByAttemptUserIdAndQuestionIdAndAttemptStatus(
                1L, 5L, AttemptStatus.FINISHED)).thenReturn(true);
        when(questionRepository.findWithAlternativesById(5L)).thenReturn(Optional.of(question));
        when(questionSolutionRepository.findByQuestionId(5L)).thenReturn(Optional.of(solution));

        QuestionFeedbackResponse response = service.feedback(5L);

        assertThat(response.correctLabel()).isEqualTo("B");
        assertThat(response.alternatives()).hasSize(1);
        assertThat(response.alternatives().get(0).explanation()).isEqualTo("Porque sim");
        assertThat(response.solution().summary()).isEqualTo("Resumo");
    }

    private Question question(Long id) {

        Question question = new Question();

        question.setId(id);
        question.setStatement("Enunciado " + id);

        return question;
    }
}