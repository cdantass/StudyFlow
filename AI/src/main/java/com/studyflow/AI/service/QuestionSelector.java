
package com.studyflow.AI.service;

import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.repository.projection.AnswerHistoryRow;
import com.studyflow.AI.repository.projection.PoolRow;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Seleciona questões de um pool previamente filtrado
 * por origem e pelos assuntos solicitados.
 *
 * Classe pura: não utiliza Spring, banco de dados ou entidades JPA.
 */
@Component
public final class QuestionSelector {

    private static final Duration OLD_QUESTION_AGE =
            Duration.ofDays(15);

    public List<SelectedQuestion> select(
            List<PoolRow> poolRows,
            List<AnswerHistoryRow> historyRows,
            Collection<Long> requestedTopicIds,
            DifficultyChoice difficultyChoice,
            int quantity,
            Instant now
    ) {

        Objects.requireNonNull(poolRows);
        Objects.requireNonNull(historyRows);
        Objects.requireNonNull(requestedTopicIds);
        Objects.requireNonNull(difficultyChoice);
        Objects.requireNonNull(now);

        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        Set<Long> topicIds = requestedTopicIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(TreeSet::new));

        if (topicIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one topic must be selected"
            );
        }

        Map<Long, LatestAnswer> latestAnswers =
                latestAnswersByQuestion(historyRows);

        Map<Long, Map<Long, Candidate>> candidatesByTopic =
                groupCandidates(poolRows, topicIds, difficultyChoice);

        Map<Long, Integer> selectedPerTopic = new TreeMap<>();

        topicIds.forEach(topicId ->
                selectedPerTopic.put(topicId, 0)
        );

        Set<Long> selectedQuestionIds = new HashSet<>();
        Set<Long> exhaustedTopics = new HashSet<>();

        List<SelectedQuestion> selected =
                new ArrayList<>(quantity);

        while (selected.size() < quantity) {

            Long topicId = selectedPerTopic.keySet().stream()
                    .filter(id -> !exhaustedTopics.contains(id))
                    .min(
                            Comparator
                                    .comparingInt(
                                            (Long id) -> selectedPerTopic.get(id)
                                    )
                                    .thenComparingLong(Long::longValue)
                    )
                    .orElse(null);

            if (topicId == null) {
                break;
            }

            Map<Long, Candidate> topicCandidates =
                    candidatesByTopic.getOrDefault(topicId, Map.of());

            Candidate candidate = topicCandidates.values().stream()
                    .filter(item ->
                            !selectedQuestionIds.contains(item.questionId())
                    )
                    .min(
                            Comparator
                                    .comparingInt(
                                            (Candidate item) ->
                                                    priorityOf(
                                                            latestAnswers.get(item.questionId()),
                                                            now
                                                    ).rank
                                    )
                                    .thenComparing(
                                            Candidate::isPrimary,
                                            Comparator.reverseOrder()
                                    )
                                    .thenComparing(Candidate::questionId)
                    )
                    .orElse(null);

            if (candidate == null) {
                exhaustedTopics.add(topicId);
                continue;
            }

            selectedQuestionIds.add(candidate.questionId());

            selectedPerTopic.compute(
                    topicId,
                    (ignored, count) -> count + 1
            );

            selected.add(
                    new SelectedQuestion(
                            candidate.questionId(),
                            candidate.difficulty(),
                            candidate.disciplineId(),
                            candidate.topicId()
                    )
            );
        }

        if (selected.size() < quantity) {
            throw new IllegalArgumentException(
                    "Insufficient questions: requested "
                            + quantity
                            + ", selected "
                            + selected.size()
            );
        }

        return List.copyOf(selected);
    }

    /**
     * Conta questões únicas disponíveis.
     * Uma questão associada a vários assuntos conta apenas uma vez.
     */
    public int countAvailable(
            List<PoolRow> poolRows,
            Collection<Long> requestedTopicIds,
            DifficultyChoice difficultyChoice
    ) {

        Objects.requireNonNull(poolRows);
        Objects.requireNonNull(requestedTopicIds);
        Objects.requireNonNull(difficultyChoice);

        Set<Long> topicIds = new HashSet<>(requestedTopicIds);

        return (int) poolRows.stream()
                .filter(Objects::nonNull)
                .filter(row ->
                        row.getQuestionId() != null
                                && topicIds.contains(row.getTopicId())
                )
                .filter(row ->
                        matchesDifficulty(
                                row.getDifficulty(),
                                difficultyChoice
                        )
                )
                .map(PoolRow::getQuestionId)
                .distinct()
                .count();
    }

    private Map<Long, Map<Long, Candidate>> groupCandidates(
            List<PoolRow> poolRows,
            Set<Long> topicIds,
            DifficultyChoice difficultyChoice
    ) {

        Map<Long, Map<Long, Candidate>> grouped = new TreeMap<>();

        for (PoolRow row : poolRows) {

            if (row == null
                    || row.getQuestionId() == null
                    || row.getTopicId() == null) {
                continue;
            }

            if (!topicIds.contains(row.getTopicId())
                    || !matchesDifficulty(
                    row.getDifficulty(),
                    difficultyChoice
            )) {
                continue;
            }

            QuestionDifficulty difficulty;

            try {
                difficulty = QuestionDifficulty.valueOf(
                        row.getDifficulty()
                );
            } catch (IllegalArgumentException | NullPointerException exception) {
                continue;
            }

            Candidate candidate = new Candidate(
                    row.getQuestionId(),
                    difficulty,
                    row.getDisciplineId(),
                    row.getTopicId(),
                    Boolean.TRUE.equals(row.getIsPrimary())
            );

            grouped.computeIfAbsent(
                    row.getTopicId(),
                    ignored -> new HashMap<>()
            ).merge(
                    row.getQuestionId(),
                    candidate,
                    (existing, incoming) ->
                            incoming.isPrimary() ? incoming : existing
            );
        }

        return grouped;
    }

    private Map<Long, LatestAnswer> latestAnswersByQuestion(
            List<AnswerHistoryRow> historyRows
    ) {

        Map<Long, LatestAnswer> latest = new HashMap<>();

        for (AnswerHistoryRow row : historyRows) {

            if (row == null
                    || row.getQuestionId() == null
                    || row.getAnsweredAt() == null) {
                continue;
            }

            LatestAnswer candidate = new LatestAnswer(
                    Boolean.TRUE.equals(row.getCorrect()),
                    row.getAnsweredAt()
            );

            latest.merge(
                    row.getQuestionId(),
                    candidate,
                    (current, incoming) ->
                            incoming.answeredAt().isAfter(current.answeredAt())
                                    ? incoming
                                    : current
            );
        }

        return latest;
    }

    private boolean matchesDifficulty(
            String rawDifficulty,
            DifficultyChoice choice
    ) {

        if (choice == DifficultyChoice.MIXED) {
            return isKnownDifficulty(rawDifficulty);
        }

        return choice.name().equals(rawDifficulty);
    }

    private boolean isKnownDifficulty(String rawDifficulty) {

        if (rawDifficulty == null) {
            return false;
        }

        try {
            QuestionDifficulty.valueOf(rawDifficulty);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private SelectionPriority priorityOf(
            LatestAnswer answer,
            Instant now
    ) {

        if (answer == null) {
            return SelectionPriority.UNSEEN;
        }

        if (!answer.correct()) {
            return SelectionPriority.LATEST_INCORRECT;
        }

        if (!answer.answeredAt().isAfter(
                now.minus(OLD_QUESTION_AGE)
        )) {
            return SelectionPriority.OLD;
        }

        return SelectionPriority.RECENTLY_ANSWERED_CORRECT;
    }

    public record SelectedQuestion(
            Long questionId,
            QuestionDifficulty difficulty,
            Long disciplineId,
            Long topicId
    ) {
    }

    private record Candidate(
            Long questionId,
            QuestionDifficulty difficulty,
            Long disciplineId,
            Long topicId,
            boolean isPrimary
    ) {
    }

    private record LatestAnswer(
            boolean correct,
            Instant answeredAt
    ) {
    }

    private enum SelectionPriority {

        UNSEEN(0),
        LATEST_INCORRECT(1),
        OLD(2),
        RECENTLY_ANSWERED_CORRECT(3);

        private final int rank;

        SelectionPriority(int rank) {
            this.rank = rank;
        }
    }
}
