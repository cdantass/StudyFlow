
package com.studyflow.AI.service;

import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.repository.projection.AnswerHistoryRow;
import com.studyflow.AI.repository.projection.PoolRow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuestionSelectorTest {

    private static final Instant NOW =
            Instant.parse("2026-11-16T15:00:00Z");

    private QuestionSelector selector;

    @BeforeEach
    void setUp() {
        selector = new QuestionSelector();
    }

    @Test
    @DisplayName("Prioriza inéditas, erradas, antigas e acertos recentes")
    void prioritizesByLatestStudentHistory() {

        List<PoolRow> pool = List.of(
                pool(1L, 10L, "MEDIUM", true),
                pool(2L, 10L, "MEDIUM", true),
                pool(3L, 10L, "MEDIUM", true),
                pool(4L, 10L, "MEDIUM", true)
        );

        List<AnswerHistoryRow> history = List.of(
                history(2L, false, NOW.minusSeconds(60)),
                history(3L, true, NOW.minusSeconds(15L * 24 * 60 * 60)),
                history(4L, true, NOW.minusSeconds(60))
        );

        List<QuestionSelector.SelectedQuestion> selected =
                selector.select(
                        pool,
                        history,
                        Set.of(10L),
                        DifficultyChoice.MEDIUM,
                        4,
                        NOW
                );

        assertThat(selected)
                .extracting(QuestionSelector.SelectedQuestion::questionId)
                .containsExactly(1L, 2L, 3L, 4L);
    }

    @Test
    @DisplayName("Considera somente a resposta mais recente")
    void latestAnswerOverridesOlderAnswer() {

        List<PoolRow> pool = List.of(
                pool(10L, 1L, "EASY", true),
                pool(11L, 1L, "EASY", true)
        );

        List<AnswerHistoryRow> history = List.of(
                history(10L, true, NOW.minusSeconds(30)),
                history(10L, false, NOW.minusSeconds(300)),

                history(11L, false, NOW.minusSeconds(20)),
                history(11L, true, NOW.minusSeconds(400))
        );

        List<QuestionSelector.SelectedQuestion> selected =
                selector.select(
                        pool,
                        history,
                        Set.of(1L),
                        DifficultyChoice.EASY,
                        1,
                        NOW
                );

        assertThat(selected)
                .singleElement()
                .extracting(QuestionSelector.SelectedQuestion::questionId)
                .isEqualTo(11L);
    }

    @Test
    @DisplayName("Considera antiga a questão respondida há exatamente 15 dias")
    void questionAtFifteenDayBoundaryIsOld() {

        List<PoolRow> pool = List.of(
                pool(1L, 1L, "HARD", true),
                pool(2L, 1L, "HARD", true)
        );

        List<AnswerHistoryRow> history = List.of(
                history(1L, true, NOW.minusSeconds(15L * 24 * 60 * 60)),
                history(2L, true, NOW.minusSeconds(14L * 24 * 60 * 60))
        );

        List<QuestionSelector.SelectedQuestion> selected =
                selector.select(
                        pool,
                        history,
                        Set.of(1L),
                        DifficultyChoice.HARD,
                        1,
                        NOW
                );

        assertThat(selected.getFirst().questionId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Distribui questões de forma equilibrada entre assuntos")
    void balancesQuestionsAcrossTopics() {

        List<PoolRow> pool = List.of(
                pool(1L, 10L, "MEDIUM", true),
                pool(2L, 10L, "MEDIUM", true),
                pool(3L, 10L, "MEDIUM", true),

                pool(4L, 20L, "MEDIUM", true),
                pool(5L, 20L, "MEDIUM", true),
                pool(6L, 20L, "MEDIUM", true)
        );

        List<QuestionSelector.SelectedQuestion> selected =
                selector.select(
                        pool,
                        List.of(),
                        Set.of(10L, 20L),
                        DifficultyChoice.MEDIUM,
                        4,
                        NOW
                );

        assertThat(selected)
                .extracting(QuestionSelector.SelectedQuestion::topicId)
                .containsExactly(10L, 20L, 10L, 20L);
    }

    @Test
    @DisplayName("Não repete questão associada a vários assuntos")
    void doesNotRepeatQuestionAcrossTopics() {

        List<PoolRow> pool = List.of(
                pool(1L, 10L, "EASY", true),
                pool(1L, 20L, "EASY", false)
        );

        assertThatThrownBy(() ->
                selector.select(
                        pool,
                        List.of(),
                        Set.of(10L, 20L),
                        DifficultyChoice.EASY,
                        2,
                        NOW
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Insufficient questions");
    }

    @Test
    @DisplayName("MIXED aceita todas as dificuldades")
    void mixedAcceptsEveryKnownDifficulty() {

        List<PoolRow> pool = List.of(
                pool(1L, 1L, "EASY", true),
                pool(2L, 1L, "MEDIUM", true),
                pool(3L, 1L, "HARD", true)
        );

        List<QuestionSelector.SelectedQuestion> selected =
                selector.select(
                        pool,
                        List.of(),
                        Set.of(1L),
                        DifficultyChoice.MIXED,
                        3,
                        NOW
                );

        assertThat(selected)
                .extracting(QuestionSelector.SelectedQuestion::difficulty)
                .containsExactly(
                        QuestionDifficulty.EASY,
                        QuestionDifficulty.MEDIUM,
                        QuestionDifficulty.HARD
                );
    }

    @Test
    @DisplayName("Dificuldade específica não mistura outras dificuldades")
    void specificDifficultyDoesNotMix() {

        List<PoolRow> pool = List.of(
                pool(1L, 1L, "EASY", true),
                pool(2L, 1L, "MEDIUM", true)
        );

        List<QuestionSelector.SelectedQuestion> selected =
                selector.select(
                        pool,
                        List.of(),
                        Set.of(1L),
                        DifficultyChoice.MEDIUM,
                        1,
                        NOW
                );

        assertThat(selected.getFirst().questionId()).isEqualTo(2L);

        assertThat(
                selector.countAvailable(
                        pool,
                        Set.of(1L),
                        DifficultyChoice.MIXED
                )
        ).isEqualTo(2);
    }

    private PoolRow pool(
            Long questionId,
            Long topicId,
            String difficulty,
            boolean primary
    ) {

        return new PoolRow() {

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
                return topicId;
            }

            @Override
            public Boolean getIsPrimary() {
                return primary;
            }

            @Override
            public Long getDisciplineId() {
                return 100L + topicId;
            }
        };
    }

    private AnswerHistoryRow history(
            Long questionId,
            Boolean correct,
            Instant answeredAt
    ) {

        return new AnswerHistoryRow() {

            @Override
            public Long getQuestionId() {
                return questionId;
            }

            @Override
            public Boolean getCorrect() {
                return correct;
            }

            @Override
            public Instant getAnsweredAt() {
                return answeredAt;
            }
        };
    }
}
