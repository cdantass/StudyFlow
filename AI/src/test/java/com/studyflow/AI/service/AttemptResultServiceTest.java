package com.studyflow.AI.service;

import com.studyflow.AI.dto.common.PageResponse;
import com.studyflow.AI.dto.practice.AttemptResultResponse;
import com.studyflow.AI.dto.practice.AttemptSummaryResponse;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptStat;
import com.studyflow.AI.entity.Discipline;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.entity.User;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.QuestionOrigin;
import com.studyflow.AI.entity.enums.StatDimension;

import com.studyflow.AI.infra.exception.BusinessException;
import com.studyflow.AI.infra.exception.NotFoundException;

import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.AttemptStatRepository;
import com.studyflow.AI.repository.DisciplineRepository;
import com.studyflow.AI.repository.TopicRepository;

import com.studyflow.AI.security.CurrentUserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttemptResultServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private AttemptStatRepository attemptStatRepository;

    @Mock
    private DisciplineRepository disciplineRepository;

    @Mock
    private TopicRepository topicRepository;

    @InjectMocks
    private AttemptResultService service;

    private Attempt attempt;

    @BeforeEach
    void setUp() {

        User user = new User(1L, "Student", "student@test.com", "password", true);

        lenient().when(currentUserService.getCurrentUser()).thenReturn(user);

        attempt = new Attempt();
        attempt.setId(7L);
        attempt.setUser(user);
        attempt.setOrigin(QuestionOrigin.OFFICIAL);
        attempt.setDifficultyChoice(DifficultyChoice.MIXED);
        attempt.setRequestedQuantity(2);
        attempt.setStatus(AttemptStatus.FINISHED);
        attempt.setStartedAt(Instant.now().minusSeconds(300));
        attempt.setFinishedAt(Instant.now());
        attempt.setTotalPausedSeconds(0L);
        attempt.setEffectiveSeconds(300L);
        attempt.setCorrectCount(1);
        attempt.setTotalCount(2);
    }

    @Test
    @DisplayName("Resultado de tentativa de outro aluno devolve 404")
    void shouldHideResultFromOtherStudents() {

        when(attemptRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getResult(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Resultado só existe para tentativa finalizada")
    void shouldRejectResultOfUnfinishedAttempt() {

        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        when(attemptRepository.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(attempt));

        assertThatThrownBy(() -> service.getResult(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("ATTEMPT_NOT_FINISHED"));
    }

    @Test
    @DisplayName("Resultado traz totais, tempo e desempenho por disciplina e assunto")
    void shouldBuildResult() {

        when(attemptRepository.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(attempt));

        when(attemptStatRepository.findByAttemptId(7L)).thenReturn(stats());

        when(disciplineRepository.findAllById(any()))
                .thenReturn(List.of(discipline(100L, "Matemática")));

        when(topicRepository.findAllById(any()))
                .thenReturn(List.of(topic(10L, "Porcentagem"), topic(11L, "Geometria")));

        AttemptResultResponse result = service.getResult(7L);

        assertThat(result.totals().correct()).isEqualTo(1);
        assertThat(result.totals().wrong()).isEqualTo(1);
        assertThat(result.totals().percent()).isEqualTo(50.0);
        assertThat(result.time().effectiveSeconds()).isEqualTo(300L);
        assertThat(result.byDifficulty()).hasSize(3);
        assertThat(result.byDiscipline()).extracting("name").containsExactly("Matemática");
        assertThat(result.byTopic()).extracting("name").containsExactly("Geometria", "Porcentagem");
    }

    @Test
    @DisplayName("Histórico limita o tamanho da página e traz nomes ordenados")
    void shouldBuildHistoryAndClampPageSize() {

        when(attemptRepository.findByUserIdAndStatusOrderByFinishedAtDesc(
                eq(1L), eq(AttemptStatus.FINISHED), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(attempt), PageRequest.of(0, 50), 1));

        when(attemptStatRepository.findByAttemptIdIn(anyCollection())).thenReturn(stats());

        when(disciplineRepository.findAllById(any()))
                .thenReturn(List.of(discipline(100L, "Matemática")));

        when(topicRepository.findAllById(any()))
                .thenReturn(List.of(topic(10L, "Porcentagem"), topic(11L, "Geometria")));

        PageResponse<AttemptSummaryResponse> page = service.history(0, 500);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);

        verify(attemptRepository).findByUserIdAndStatusOrderByFinishedAtDesc(
                eq(1L), eq(AttemptStatus.FINISHED), pageable.capture()
        );

        assertThat(pageable.getValue().getPageSize()).isEqualTo(50);
        assertThat(page.totalElements()).isEqualTo(1);

        AttemptSummaryResponse item = page.content().get(0);

        assertThat(item.id()).isEqualTo(7L);
        assertThat(item.percent()).isEqualTo(50.0);
        assertThat(item.disciplines()).containsExactly("Matemática");
        assertThat(item.topics()).containsExactly("Geometria", "Porcentagem");
    }

    @Test
    @DisplayName("Histórico vazio não consulta estatísticas")
    void shouldReturnEmptyHistory() {

        when(attemptRepository.findByUserIdAndStatusOrderByFinishedAtDesc(
                eq(1L), eq(AttemptStatus.FINISHED), any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        PageResponse<AttemptSummaryResponse> page = service.history(0, 10);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isZero();
    }

    @Test
    @DisplayName("Página negativa é rejeitada")
    void shouldRejectNegativePage() {

        assertThatThrownBy(() -> service.history(-1, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ------------------------------------------------------------------

    private List<AttemptStat> stats() {

        return List.of(
                stat(StatDimension.DIFFICULTY, QuestionDifficulty.EASY, null, 2, 1),
                stat(StatDimension.DISCIPLINE, null, 100L, 2, 1),
                stat(StatDimension.TOPIC, null, 10L, 1, 1),
                stat(StatDimension.TOPIC, null, 11L, 1, 0)
        );
    }

    private AttemptStat stat(
            StatDimension dimension,
            QuestionDifficulty difficulty,
            Long refId,
            int total,
            int correct
    ) {

        AttemptStat stat = new AttemptStat();

        stat.setAttempt(attempt);
        stat.setDimension(dimension);
        stat.setDifficulty(difficulty);
        stat.setRefId(refId);
        stat.setTotal(total);
        stat.setCorrect(correct);

        return stat;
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
}