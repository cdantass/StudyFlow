package com.studyflow.AI.service;

import com.studyflow.AI.dto.practice.AttemptQuestionNavItem;
import com.studyflow.AI.dto.practice.AttemptQuestionResponse;
import com.studyflow.AI.dto.practice.AttemptResultResponse;
import com.studyflow.AI.dto.practice.AttemptStateResponse;
import com.studyflow.AI.dto.practice.SaveAnswerRequest;
import com.studyflow.AI.dto.practice.SaveAnswerResponse;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptAnswer;
import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.AttemptStat;
import com.studyflow.AI.entity.Discipline;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.QuestionAlternative;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.entity.User;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.QuestionOrigin;
import com.studyflow.AI.entity.enums.StatDimension;

import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;

import com.studyflow.AI.repository.AttemptAnswerRepository;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.AttemptStatRepository;
import com.studyflow.AI.repository.DisciplineRepository;
import com.studyflow.AI.repository.FavoriteQuestionRepository;
import com.studyflow.AI.repository.TopicRepository;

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

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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
class AttemptExecutionServiceTest {

    private static final Long ATTEMPT_ID = 7L;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private AttemptQuestionRepository attemptQuestionRepository;

    @Mock
    private AttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private AttemptStatRepository attemptStatRepository;

    @Mock
    private FavoriteQuestionRepository favoriteQuestionRepository;

    @Mock
    private DisciplineRepository disciplineRepository;

    @Mock
    private TopicRepository topicRepository;

    @Captor
    private ArgumentCaptor<List<AttemptStat>> statsCaptor;

    @Captor
    private ArgumentCaptor<AttemptAnswer> answerCaptor;

    @Mock
    private ErrorReviewService errorReviewService;

    @InjectMocks
    private AttemptExecutionService service;

    private User user;
    private Attempt attempt;

    @BeforeEach
    void setUp() {

        user = new User(1L, "Student", "student@test.com", "password", true);

        attempt = newAttempt(AttemptStatus.IN_PROGRESS);

        lenient().when(currentUserService.getCurrentUser()).thenReturn(user);

        lenient().when(attemptRepository.findByIdAndUserId(ATTEMPT_ID, 1L))
                .thenReturn(Optional.of(attempt));

        lenient().when(attemptRepository.findByIdAndUserIdForUpdate(ATTEMPT_ID, 1L))
                .thenReturn(Optional.of(attempt));
    }

    // ------------------------------------------------------------------
    // Consulta
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Tentativa de outro aluno é indistinguível de inexistente")
    void shouldHideAttemptFromOtherStudents() {

        when(attemptRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getState(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Sem tentativa ativa, findActive devolve vazio")
    void shouldReturnEmptyWhenThereIsNoActiveAttempt() {

        when(attemptRepository.findFirstByUserIdAndStatusIn(eq(1L), anyCollection()))
                .thenReturn(Optional.empty());

        assertThat(service.findActive()).isEmpty();
    }

    @Test
    @DisplayName("Com tentativa ativa, findActive devolve o estado")
    void shouldReturnStateOfActiveAttempt() {

        when(attemptRepository.findFirstByUserIdAndStatusIn(eq(1L), anyCollection()))
                .thenReturn(Optional.of(attempt));

        Optional<AttemptStateResponse> state = service.findActive();

        assertThat(state).isPresent();
        assertThat(state.get().id()).isEqualTo(ATTEMPT_ID);
        assertThat(state.get().status()).isEqualTo(AttemptStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("Estado traz navegação (respondidas/favoritas) e tempo efetivo sem as pausas")
    void shouldBuildStateWithNavigationAndEffectiveTime() {

        attempt.setTotalPausedSeconds(100L);

        List<AttemptQuestion> questions = List.of(
                attemptQuestion(101L, 1, question(1L, "A", "A", "B"), QuestionDifficulty.EASY, 100L, 10L),
                attemptQuestion(102L, 2, question(2L, "B", "A", "B"), QuestionDifficulty.MEDIUM, 100L, 11L),
                attemptQuestion(103L, 3, question(3L, "A", "A", "B"), QuestionDifficulty.HARD, 200L, 10L)
        );

        when(attemptQuestionRepository.findWithQuestionByAttemptId(ATTEMPT_ID)).thenReturn(questions);
        when(attemptAnswerRepository.findAnsweredPositions(ATTEMPT_ID)).thenReturn(List.of(1, 3));
        when(favoriteQuestionRepository.findFavoriteQuestionIds(eq(1L), anyCollection()))
                .thenReturn(Set.of(2L));

        AttemptStateResponse state = service.getState(ATTEMPT_ID);

        assertThat(state.answeredCount()).isEqualTo(2);
        assertThat(state.quantity()).isEqualTo(3);

        // iniciada há 600s, 100s em pausa => ~500s efetivos
        assertThat(state.elapsedSeconds()).isBetween(499L, 503L);

        assertThat(state.questions())
                .extracting(AttemptQuestionNavItem::position, AttemptQuestionNavItem::answered, AttemptQuestionNavItem::favorite)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(1, true, false),
                        org.assertj.core.groups.Tuple.tuple(2, false, true),
                        org.assertj.core.groups.Tuple.tuple(3, true, false)
                );
    }

    @Test
    @DisplayName("Carrega a questão com a resposta já marcada, sem expor gabarito")
    void shouldLoadQuestionWithSelectedLabel() {

        AttemptQuestion attemptQuestion =
                attemptQuestion(101L, 1, question(1L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L);

        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 1))
                .thenReturn(Optional.of(attemptQuestion));

        when(attemptAnswerRepository.findByAttemptQuestionId(101L))
                .thenReturn(Optional.of(answer(attemptQuestion, "C", 10)));

        when(favoriteQuestionRepository.existsByUserIdAndQuestionId(1L, 1L)).thenReturn(true);

        AttemptQuestionResponse response = service.getQuestion(ATTEMPT_ID, 1);

        assertThat(response.position()).isEqualTo(1);
        assertThat(response.total()).isEqualTo(3);
        assertThat(response.selectedLabel()).isEqualTo("C");
        assertThat(response.favorite()).isTrue();
        assertThat(response.alternatives()).hasSize(5);
    }

    @Test
    @DisplayName("Posição inexistente na tentativa devolve 404")
    void shouldFailWhenPositionDoesNotExist() {

        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 9))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getQuestion(ATTEMPT_ID, 9))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Não carrega questão com a tentativa pausada")
    void shouldNotLoadQuestionWhilePaused() {

        pause(attempt, 60);

        assertThatThrownBy(() -> service.getQuestion(ATTEMPT_ID, 1))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("ATTEMPT_PAUSED"));

        verify(attemptQuestionRepository, never())
                .findWithQuestionByAttemptIdAndPosition(any(), any(Integer.class));
    }

    // ------------------------------------------------------------------
    // Respostas
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Primeira resposta: normaliza a letra, grava o tempo e não conta troca")
    void shouldCreateAnswer() {

        AttemptQuestion attemptQuestion =
                attemptQuestion(101L, 1, question(1L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L);

        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 1))
                .thenReturn(Optional.of(attemptQuestion));

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID)).thenReturn(List.of());

        SaveAnswerResponse response = service.saveAnswer(ATTEMPT_ID, 1, new SaveAnswerRequest("b", 30));

        verify(attemptAnswerRepository).save(answerCaptor.capture());

        AttemptAnswer saved = answerCaptor.getValue();

        assertThat(saved.getSelectedLabel()).isEqualTo("B");
        assertThat(saved.getChangeCount()).isZero();
        assertThat(saved.getTimeSpentSeconds()).isEqualTo(30);
        assertThat(saved.getAttemptQuestion()).isSameAs(attemptQuestion);
        assertThat(saved.getCorrect()).isNull();

        assertThat(response.position()).isEqualTo(1);
        assertThat(response.selectedLabel()).isEqualTo("B");
        assertThat(response.answeredCount()).isEqualTo(1);
        assertThat(response.total()).isEqualTo(3);
    }

    @Test
    @DisplayName("Trocar de alternativa conta a troca e acumula o tempo")
    void shouldCountChangeWhenAlternativeChanges() {

        AttemptQuestion attemptQuestion =
                attemptQuestion(101L, 1, question(1L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L);

        AttemptAnswer existing = answer(attemptQuestion, "A", 20);

        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 1))
                .thenReturn(Optional.of(attemptQuestion));

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID))
                .thenReturn(List.of(existing));

        SaveAnswerResponse response = service.saveAnswer(ATTEMPT_ID, 1, new SaveAnswerRequest("C", 15));

        verify(attemptAnswerRepository).save(existing);

        assertThat(existing.getSelectedLabel()).isEqualTo("C");
        assertThat(existing.getChangeCount()).isEqualTo(1);
        assertThat(existing.getTimeSpentSeconds()).isEqualTo(35);
        assertThat(response.answeredCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Reenviar a mesma alternativa não conta troca")
    void shouldNotCountChangeWhenSameAlternative() {

        AttemptQuestion attemptQuestion =
                attemptQuestion(101L, 1, question(1L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L);

        AttemptAnswer existing = answer(attemptQuestion, "A", 20);

        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 1))
                .thenReturn(Optional.of(attemptQuestion));

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID))
                .thenReturn(List.of(existing));

        service.saveAnswer(ATTEMPT_ID, 1, new SaveAnswerRequest("A", 10));

        assertThat(existing.getChangeCount()).isZero();
        assertThat(existing.getTimeSpentSeconds()).isEqualTo(30);
    }

    @Test
    @DisplayName("Rejeita alternativa que não existe na questão")
    void shouldRejectUnknownAlternative() {

        AttemptQuestion attemptQuestion =
                attemptQuestion(101L, 1, question(1L, "B", "A", "B", "C", "D"), QuestionDifficulty.EASY, 100L, 10L);

        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 1))
                .thenReturn(Optional.of(attemptQuestion));

        assertThatThrownBy(() -> service.saveAnswer(ATTEMPT_ID, 1, new SaveAnswerRequest("E", 5)))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("INVALID_ALTERNATIVE"));

        verify(attemptAnswerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Limita o tempo informado ao tempo efetivo ainda não atribuído")
    void shouldClampTimeSpentToRemainingEffectiveTime() {

        AttemptQuestion current =
                attemptQuestion(101L, 1, question(1L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L);

        AttemptQuestion other =
                attemptQuestion(102L, 2, question(2L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L);

        // tentativa iniciada há 600s; 590s já atribuídos a outra questão => ~10s disponíveis
        when(attemptQuestionRepository.findWithQuestionByAttemptIdAndPosition(ATTEMPT_ID, 1))
                .thenReturn(Optional.of(current));

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID))
                .thenReturn(List.of(answer(other, "A", 590)));

        service.saveAnswer(ATTEMPT_ID, 1, new SaveAnswerRequest("A", 100));

        verify(attemptAnswerRepository).save(answerCaptor.capture());

        assertThat(answerCaptor.getValue().getTimeSpentSeconds()).isBetween(9, 11);
    }

    @Test
    @DisplayName("Não salva resposta com a tentativa pausada")
    void shouldNotSaveAnswerWhilePaused() {

        pause(attempt, 60);

        assertThatThrownBy(() -> service.saveAnswer(ATTEMPT_ID, 1, new SaveAnswerRequest("A", 5)))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("ATTEMPT_PAUSED"));

        verify(attemptAnswerRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // Pausar / retomar
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Pausa uma tentativa em andamento")
    void shouldPauseAttempt() {

        AttemptStateResponse state = service.pause(ATTEMPT_ID);

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.PAUSED);
        assertThat(attempt.getPausedAt()).isNotNull();
        assertThat(state.status()).isEqualTo(AttemptStatus.PAUSED);

        verify(attemptRepository).save(attempt);
    }

    @Test
    @DisplayName("Pausar de novo é idempotente e não altera pausedAt")
    void shouldBeIdempotentWhenPausingAPausedAttempt() {

        pause(attempt, 60);

        Instant pausedAt = attempt.getPausedAt();

        service.pause(ATTEMPT_ID);

        assertThat(attempt.getPausedAt()).isEqualTo(pausedAt);

        verify(attemptRepository, never()).save(any());
    }

    @Test
    @DisplayName("Não pausa tentativa finalizada")
    void shouldNotPauseFinishedAttempt() {

        attempt.setStatus(AttemptStatus.FINISHED);

        assertThatThrownBy(() -> service.pause(ATTEMPT_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("ATTEMPT_NOT_ACTIVE"));
    }

    @Test
    @DisplayName("Tempo efetivo fica congelado enquanto a tentativa está pausada")
    void shouldFreezeElapsedTimeWhilePaused() {

        // iniciada há 600s, pausada há 100s => 500s efetivos, e não cresce
        pause(attempt, 100);

        AttemptStateResponse state = service.getState(ATTEMPT_ID);

        assertThat(state.status()).isEqualTo(AttemptStatus.PAUSED);
        assertThat(state.elapsedSeconds()).isBetween(499L, 501L);
    }

    @Test
    @DisplayName("Retoma acumulando o período pausado e limpando pausedAt")
    void shouldResumeAndAccumulatePausedTime() {

        attempt.setTotalPausedSeconds(30L);

        pause(attempt, 120);

        AttemptStateResponse state = service.resume(ATTEMPT_ID);

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.IN_PROGRESS);
        assertThat(attempt.getPausedAt()).isNull();
        assertThat(attempt.getResumedAt()).isNotNull();
        assertThat(attempt.getTotalPausedSeconds()).isBetween(150L, 153L);
        assertThat(state.status()).isEqualTo(AttemptStatus.IN_PROGRESS);

        verify(attemptRepository).save(attempt);
    }

    @Test
    @DisplayName("Retomar uma tentativa em andamento é idempotente")
    void shouldBeIdempotentWhenResumingAnInProgressAttempt() {

        service.resume(ATTEMPT_ID);

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.IN_PROGRESS);
        assertThat(attempt.getTotalPausedSeconds()).isZero();

        verify(attemptRepository, never()).save(any());
    }

    // ------------------------------------------------------------------
    // Finalizar
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Não finaliza com questões sem resposta e informa as posições pendentes")
    void shouldNotFinishWithPendingAnswers() {

        List<AttemptQuestion> questions = threeQuestions();

        when(attemptQuestionRepository.findWithQuestionByAttemptId(ATTEMPT_ID)).thenReturn(questions);

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID))
                .thenReturn(List.of(answer(questions.get(0), "A", 10)));

        assertThatThrownBy(() -> service.finish(ATTEMPT_ID))
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo("PENDING_ANSWERS");
                    assertThat(exception.getDetails()).containsEntry("pendingPositions", List.of(2, 3));
                    assertThat(exception.getDetails()).containsEntry("pendingCount", 2);
                });

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.IN_PROGRESS);

        verify(attemptStatRepository, never()).saveAll(any());
        verify(attemptRepository, never()).save(any());
    }

    @Test
    @DisplayName("Finaliza corrigindo, gravando estatísticas por snapshot e congelando o tempo")
    void shouldFinishGradeAndBuildStats() {

        attempt.setTotalPausedSeconds(60L);

        List<AttemptQuestion> questions = threeQuestions();

        AttemptAnswer first = answer(questions.get(0), "A", 10);   // gabarito A  -> certa
        AttemptAnswer second = answer(questions.get(1), "C", 10);  // gabarito B  -> errada
        AttemptAnswer third = answer(questions.get(2), "D", 10);   // gabarito D  -> certa

        when(attemptQuestionRepository.findWithQuestionByAttemptId(ATTEMPT_ID)).thenReturn(questions);

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID))
                .thenReturn(List.of(first, second, third));

        when(disciplineRepository.findAllById(any()))
                .thenReturn(List.of(discipline(100L, "Matemática"), discipline(200L, "Física")));

        when(topicRepository.findAllById(any()))
                .thenReturn(List.of(topic(10L, "Porcentagem"), topic(11L, "Geometria")));

        AttemptResultResponse result = service.finish(ATTEMPT_ID);

        // correção
        assertThat(first.getCorrect()).isTrue();
        assertThat(second.getCorrect()).isFalse();
        assertThat(third.getCorrect()).isTrue();

        // tentativa
        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.FINISHED);
        assertThat(attempt.getFinishedAt()).isNotNull();
        assertThat(attempt.getCorrectCount()).isEqualTo(2);
        assertThat(attempt.getTotalCount()).isEqualTo(3);
        assertThat(attempt.getPausedAt()).isNull();

        // iniciada há 600s, 60s em pausa => ~540s
        assertThat(attempt.getEffectiveSeconds()).isBetween(539L, 543L);

        // resultado
        assertThat(result.totals().correct()).isEqualTo(2);
        assertThat(result.totals().wrong()).isEqualTo(1);
        assertThat(result.totals().total()).isEqualTo(3);
        assertThat(result.byDifficulty()).hasSize(3);

        // estatísticas
        verify(attemptStatRepository).saveAll(statsCaptor.capture());

        List<AttemptStat> stats = statsCaptor.getValue();

        assertStat(stats, StatDimension.DIFFICULTY, QuestionDifficulty.EASY, null, 2, 2);
        assertStat(stats, StatDimension.DIFFICULTY, QuestionDifficulty.MEDIUM, null, 1, 0);
        assertStat(stats, StatDimension.DISCIPLINE, null, 100L, 2, 1);
        assertStat(stats, StatDimension.DISCIPLINE, null, 200L, 1, 1);
        assertStat(stats, StatDimension.TOPIC, null, 10L, 2, 2);
        assertStat(stats, StatDimension.TOPIC, null, 11L, 1, 0);
    }

    @Test
    @DisplayName("Finalizar uma tentativa pausada fecha a pausa corrente")
    void shouldCloseOpenPauseWhenFinishing() {

        // iniciada há 600s, pausada há 100s => 500s efetivos e ~100s de pausa
        pause(attempt, 100);

        AttemptQuestion only = attemptQuestion(
                101L, 1, question(1L, "A", "A", "B"), QuestionDifficulty.EASY, 100L, 10L);

        when(attemptQuestionRepository.findWithQuestionByAttemptId(ATTEMPT_ID)).thenReturn(List.of(only));

        when(attemptAnswerRepository.findByAttemptQuestionAttemptId(ATTEMPT_ID))
                .thenReturn(List.of(answer(only, "A", 5)));

        service.finish(ATTEMPT_ID);

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.FINISHED);
        assertThat(attempt.getPausedAt()).isNull();
        assertThat(attempt.getTotalPausedSeconds()).isBetween(99L, 103L);
        assertThat(attempt.getEffectiveSeconds()).isBetween(498L, 502L);
    }

    @Test
    @DisplayName("Finalizar de novo devolve o mesmo resultado sem corrigir outra vez")
    void shouldBeIdempotentWhenFinishingAFinishedAttempt() {

        attempt.setStatus(AttemptStatus.FINISHED);
        attempt.setFinishedAt(Instant.now());
        attempt.setCorrectCount(1);
        attempt.setTotalCount(1);
        attempt.setEffectiveSeconds(300L);

        AttemptStat easy = new AttemptStat();
        easy.setDimension(StatDimension.DIFFICULTY);
        easy.setDifficulty(QuestionDifficulty.EASY);
        easy.setTotal(1);
        easy.setCorrect(1);

        when(attemptStatRepository.findByAttemptId(ATTEMPT_ID)).thenReturn(List.of(easy));

        AttemptResultResponse result = service.finish(ATTEMPT_ID);

        assertThat(result.totals().correct()).isEqualTo(1);
        assertThat(result.time().effectiveSeconds()).isEqualTo(300L);

        verify(attemptQuestionRepository, never()).findWithQuestionByAttemptId(any());
        verify(attemptAnswerRepository, never()).saveAll(any());
        verify(attemptStatRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Não finaliza tentativa abandonada")
    void shouldNotFinishAbandonedAttempt() {

        attempt.setStatus(AttemptStatus.ABANDONED);

        assertThatThrownBy(() -> service.finish(ATTEMPT_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("ATTEMPT_NOT_ACTIVE"));
    }

    // ------------------------------------------------------------------
    // Abandonar
    // ------------------------------------------------------------------

    @Test
    @DisplayName("Abandona uma tentativa pausada fechando a pausa")
    void shouldAbandonPausedAttempt() {

        pause(attempt, 60);

        AttemptStateResponse state = service.abandon(ATTEMPT_ID);

        assertThat(attempt.getStatus()).isEqualTo(AttemptStatus.ABANDONED);
        assertThat(attempt.getPausedAt()).isNull();
        assertThat(attempt.getFinishedAt()).isNotNull();
        assertThat(state.status()).isEqualTo(AttemptStatus.ABANDONED);

        verify(attemptRepository).save(attempt);
    }

    @Test
    @DisplayName("Não abandona tentativa já finalizada")
    void shouldNotAbandonFinishedAttempt() {

        attempt.setStatus(AttemptStatus.FINISHED);

        assertThatThrownBy(() -> service.abandon(ATTEMPT_ID))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("ATTEMPT_NOT_ACTIVE"));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Iniciada há 600s, 3 questões. */
    private Attempt newAttempt(AttemptStatus status) {

        Attempt result = new Attempt();

        result.setId(ATTEMPT_ID);
        result.setUser(user);
        result.setOrigin(QuestionOrigin.OFFICIAL);
        result.setDifficultyChoice(DifficultyChoice.MEDIUM);
        result.setRequestedQuantity(3);
        result.setStatus(status);
        result.setStartedAt(Instant.now().minusSeconds(600));
        result.setTotalPausedSeconds(0L);

        return result;
    }

    private void pause(Attempt target, long pausedSecondsAgo) {

        target.setStatus(AttemptStatus.PAUSED);
        target.setPausedAt(Instant.now().minusSeconds(pausedSecondsAgo));
    }

    private Question question(Long id, String correctLabel, String... labels) {

        Question question = new Question();

        question.setId(id);
        question.setCorrectLabel(correctLabel);

        for (String label : labels) {
            QuestionAlternative alternative = new QuestionAlternative();
            alternative.setLabel(label);
            alternative.setText("Texto " + label);
            question.addAlternative(alternative);
        }

        return question;
    }

    private AttemptQuestion attemptQuestion(
            Long id,
            int position,
            Question question,
            QuestionDifficulty difficulty,
            Long disciplineId,
            Long topicId
    ) {

        AttemptQuestion attemptQuestion = new AttemptQuestion();

        attemptQuestion.setId(id);
        attemptQuestion.setAttempt(attempt);
        attemptQuestion.setQuestion(question);
        attemptQuestion.setPosition(position);
        attemptQuestion.setDifficultySnapshot(difficulty);
        attemptQuestion.setDisciplineIdSnapshot(disciplineId);
        attemptQuestion.setTopicIdSnapshot(topicId);

        return attemptQuestion;
    }

    /**
     * Q1 EASY (disc 100, assunto 10, gabarito A), Q2 MEDIUM (disc 100, assunto 11, gabarito B),
     * Q3 EASY (disc 200, assunto 10, gabarito D).
     */
    private List<AttemptQuestion> threeQuestions() {

        return List.of(
                attemptQuestion(101L, 1, question(1L, "A", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 100L, 10L),
                attemptQuestion(102L, 2, question(2L, "B", "A", "B", "C", "D", "E"), QuestionDifficulty.MEDIUM, 100L, 11L),
                attemptQuestion(103L, 3, question(3L, "D", "A", "B", "C", "D", "E"), QuestionDifficulty.EASY, 200L, 10L)
        );
    }

    private AttemptAnswer answer(AttemptQuestion attemptQuestion, String label, int timeSpentSeconds) {

        AttemptAnswer answer = new AttemptAnswer();

        answer.setAttemptQuestion(attemptQuestion);
        answer.setSelectedLabel(label);
        answer.setTimeSpentSeconds(timeSpentSeconds);
        answer.setChangeCount(0);
        answer.setAnsweredAt(Instant.now());

        return answer;
    }

    private Discipline discipline(Long id, String name) {

        Discipline discipline = new Discipline();

        discipline.setId(id);
        discipline.setName(name);

        return discipline;
    }

    private Topic topic(Long id, String name) {

        Topic topic = new Topic();

        topic.setId(id);
        topic.setName(name);

        return topic;
    }

    private void assertStat(
            List<AttemptStat> stats,
            StatDimension dimension,
            QuestionDifficulty difficulty,
            Long refId,
            int total,
            int correct
    ) {

        assertThat(stats)
                .filteredOn(stat -> stat.getDimension() == dimension
                        && java.util.Objects.equals(stat.getDifficulty(), difficulty)
                        && java.util.Objects.equals(stat.getRefId(), refId))
                .singleElement()
                .satisfies(stat -> {
                    assertThat(stat.getTotal()).isEqualTo(total);
                    assertThat(stat.getCorrect()).isEqualTo(correct);
                });
    }
}
