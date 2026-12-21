
package com.studyflow.AI.service;

import com.studyflow.AI.dto.practice.CreateAttemptRequest;
import com.studyflow.AI.dto.practice.PracticeAvailabilityResponse;
import com.studyflow.AI.dto.practice.AttemptStateResponse;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.Question;
import com.studyflow.AI.entity.Topic;
import com.studyflow.AI.entity.User;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.QuestionOrigin;

import com.studyflow.AI.infra.exception.BusinessException;

import com.studyflow.AI.repository.AttemptAnswerRepository;
import com.studyflow.AI.repository.AttemptQuestionRepository;
import com.studyflow.AI.repository.AttemptRepository;
import com.studyflow.AI.repository.FavoriteQuestionRepository;
import com.studyflow.AI.repository.QuestionRepository;
import com.studyflow.AI.repository.TopicRepository;

import com.studyflow.AI.repository.projection.PoolRow;
import com.studyflow.AI.security.CurrentUserService;

import org.springframework.http.HttpStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PracticeServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private TopicRepository topicRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private AttemptRepository attemptRepository;

    @Mock
    private AttemptQuestionRepository attemptQuestionRepository;

    @Mock
    private AttemptAnswerRepository attemptAnswerRepository;

    @Mock
    private FavoriteQuestionRepository favoriteQuestionRepository;

    @Spy
    private QuestionSelector questionSelector = new QuestionSelector();

    @InjectMocks
    private PracticeService practiceService;

    private User user;
    private Topic topic;

    @BeforeEach
    void setUp() {

        user = new User(
                1L,
                "Student",
                "student@test.com",
                "password",
                true
        );

        topic = new Topic();
        topic.setId(10L);
        topic.setName("Porcentagem");
        topic.setActive(true);

        when(currentUserService.getCurrentUser())
                .thenReturn(user);

        when(topicRepository.findByIdInAndActiveTrue(anyCollection()))
                .thenReturn(List.of(topic));
    }

    @Test
    @DisplayName("Deve permitir prática quando há questões suficientes")
    void shouldAllowPracticeWhenQuestionsAreAvailable() {

        List<PoolRow> pool = createPool(5, "MEDIUM");

        when(questionRepository.findApprovedPoolRows(
                eq("OFFICIAL"),
                anyCollection()
        )).thenReturn(pool);

        CreateAttemptRequest request = request(
                DifficultyChoice.MEDIUM,
                5
        );

        PracticeAvailabilityResponse response =
                practiceService.checkAvailability(request);

        assertThat(response.canStart()).isTrue();
        assertThat(response.availableForChoice()).isEqualTo(5);
        assertThat(response.availableMixed()).isEqualTo(5);
        assertThat(response.difficulty())
                .isEqualTo(DifficultyChoice.MEDIUM);
    }

    @Test
    @DisplayName("Deve sugerir MIXED sem alterar a dificuldade solicitada")
    void shouldSuggestMixedWhenSelectedDifficultyIsInsufficient() {

        List<PoolRow> pool = new ArrayList<>();

        pool.addAll(createPool(4, "MEDIUM"));
        pool.addAll(createPool(1, "EASY", 5));

        when(questionRepository.findApprovedPoolRows(
                eq("OFFICIAL"),
                anyCollection()
        )).thenReturn(pool);

        CreateAttemptRequest request = request(
                DifficultyChoice.MEDIUM,
                5
        );

        PracticeAvailabilityResponse response =
                practiceService.checkAvailability(request);

        assertThat(response.canStart()).isFalse();
        assertThat(response.availableForChoice()).isEqualTo(4);

        assertThat(response.canStartMixed()).isTrue();
        assertThat(response.availableMixed()).isEqualTo(5);

        assertThat(response.difficulty())
                .isEqualTo(DifficultyChoice.MEDIUM);
    }

    @Test
    @DisplayName("Não deve criar tentativa quando a quantidade é insuficiente")
    void shouldNotCreateAttemptWhenQuestionsAreInsufficient() {

        List<PoolRow> pool = createPool(4, "MEDIUM");

        when(questionRepository.findApprovedPoolRows(
                eq("OFFICIAL"),
                anyCollection()
        )).thenReturn(pool);

        CreateAttemptRequest request = request(
                DifficultyChoice.MEDIUM,
                5
        );

        assertThatThrownBy(() ->
                practiceService.createAttempt(request)
        )
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Not enough approved questions");

        verify(attemptRepository, never()).save(any());
        verify(attemptQuestionRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Deve criar tentativa com questões e posições corretas")
    void shouldCreateAttemptWithSelectedQuestions() {

        List<PoolRow> pool = createPool(5, "MEDIUM");

        List<Question> questions = new ArrayList<>();

        for (long id = 1; id <= 5; id++) {
            Question question = new Question();
            question.setId(id);
            questions.add(question);
        }

        when(questionRepository.findApprovedPoolRows(
                eq("OFFICIAL"),
                anyCollection()
        )).thenReturn(pool);

        when(attemptAnswerRepository.findHistory(
                eq(1L),
                eq(AttemptStatus.FINISHED),
                anyCollection()
        )).thenReturn(List.of());

        when(questionRepository.findAllById(anyList()))
                .thenReturn(questions);

        when(attemptRepository.save(any(Attempt.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(attemptQuestionRepository.saveAll(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(favoriteQuestionRepository.findFavoriteQuestionIds(
                eq(1L),
                anyCollection()
        )).thenReturn(Set.of());

        CreateAttemptRequest request = request(
                DifficultyChoice.MEDIUM,
                5
        );

        AttemptStateResponse response =
                practiceService.createAttempt(request);

        assertThat(response).isNotNull();
        assertThat(response.status())
                .isEqualTo(AttemptStatus.IN_PROGRESS);

        assertThat(response.quantity()).isEqualTo(5);
        assertThat(response.answeredCount()).isZero();
        assertThat(response.questions()).hasSize(5);

        ArgumentCaptor<Attempt> attemptCaptor =
                ArgumentCaptor.forClass(Attempt.class);

        verify(attemptRepository).save(attemptCaptor.capture());

        Attempt savedAttempt = attemptCaptor.getValue();

        assertThat(savedAttempt.getUser().getId()).isEqualTo(1L);
        assertThat(savedAttempt.getOrigin())
                .isEqualTo(QuestionOrigin.OFFICIAL);

        assertThat(savedAttempt.getDifficultyChoice())
                .isEqualTo(DifficultyChoice.MEDIUM);

        assertThat(savedAttempt.getStatus())
                .isEqualTo(AttemptStatus.IN_PROGRESS);

        ArgumentCaptor<Iterable<AttemptQuestion>> questionsCaptor =
                ArgumentCaptor.forClass(Iterable.class);

        verify(attemptQuestionRepository)
                .saveAll(questionsCaptor.capture());

        List<AttemptQuestion> savedQuestions = new ArrayList<>();

        questionsCaptor.getValue().forEach(savedQuestions::add);

        assertThat(savedQuestions).hasSize(5);

        assertThat(savedQuestions)
                .extracting(AttemptQuestion::getPosition)
                .containsExactly(1, 2, 3, 4, 5);

        assertThat(savedQuestions)
                .allSatisfy(question -> {
                    assertThat(question.getAttempt())
                            .isSameAs(savedAttempt);

                    assertThat(question.getDifficultySnapshot())
                            .isEqualTo(QuestionDifficulty.MEDIUM);

                    assertThat(question.getTopicIdSnapshot())
                            .isEqualTo(10L);
                });
    }

    @Test
    @DisplayName("Não deve criar tentativa quando o aluno já tem uma ativa")
    void shouldNotCreateAttemptWhenStudentAlreadyHasActiveAttempt() {

        Attempt active = new Attempt();
        active.setId(99L);
        active.setStatus(AttemptStatus.PAUSED);

        when(attemptRepository.findFirstByUserIdAndStatusIn(
                eq(1L),
                anyCollection()
        )).thenReturn(Optional.of(active));

        CreateAttemptRequest request = request(
                DifficultyChoice.MEDIUM,
                5
        );

        assertThatThrownBy(() ->
                practiceService.createAttempt(request)
        )
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo("ACTIVE_ATTEMPT_EXISTS");
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getDetails()).containsEntry("attemptId", 99L);
                });

        verify(questionRepository, never()).findApprovedPoolRows(any(), anyCollection());
        verify(attemptRepository, never()).save(any());
    }

    private CreateAttemptRequest request(
            DifficultyChoice difficulty,
            int quantity
    ) {

        return new CreateAttemptRequest(
                QuestionOrigin.OFFICIAL,
                List.of(10L),
                difficulty,
                quantity
        );
    }

    private List<PoolRow> createPool(
            int quantity,
            String difficulty
    ) {

        return createPool(quantity, difficulty, 1);
    }

    private List<PoolRow> createPool(
            int quantity,
            String difficulty,
            long firstId
    ) {

        List<PoolRow> rows = new ArrayList<>();

        for (int i = 0; i < quantity; i++) {

            Long questionId = firstId + i;

            rows.add(new PoolRow() {

                @Override
                public Long getQuestionId() {
                    return questionId;
                }

                @Override
                public String getDifficulty() {
                    return difficulty;
                }

                @Override
                public Long getTopicId() {
                    return 10L;
                }

                @Override
                public Boolean getIsPrimary() {
                    return true;
                }

                @Override
                public Long getDisciplineId() {
                    return 1L;
                }
            });
        }

        return rows;
    }
}
