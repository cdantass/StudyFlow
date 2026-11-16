package com.studyflow.AI.mapper;

import com.studyflow.AI.dto.practice.AttemptResultResponse;
import com.studyflow.AI.dto.practice.AttemptSummaryResponse;
import com.studyflow.AI.dto.practice.DifficultyStatResponse;
import com.studyflow.AI.dto.practice.GroupStatResponse;
import com.studyflow.AI.dto.practice.TimeResponse;
import com.studyflow.AI.dto.practice.TotalsResponse;
import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.AttemptStat;
import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.StatDimension;
import com.studyflow.AI.service.PerformanceMath;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class ResultMapper {

    private static final String UNKNOWN_NAME = "—";

    private ResultMapper() {
    }

    public static AttemptResultResponse toResult(
            Attempt attempt,
            List<AttemptStat> stats,
            Map<Long, String> disciplineNames,
            Map<Long, String> topicNames
    ) {

        requireFinished(attempt);

        int total = attempt.getTotalCount();
        int correct = attempt.getCorrectCount();
        long effective = attempt.getEffectiveSeconds();
        long paused = attempt.getTotalPausedSeconds() == null ? 0L : attempt.getTotalPausedSeconds();

        return new AttemptResultResponse(
                attempt.getId(),
                attempt.getOrigin(),
                attempt.getDifficultyChoice(),
                attempt.getStartedAt(),
                attempt.getFinishedAt(),
                new TotalsResponse(correct, total - correct, total, PerformanceMath.percent(correct, total)),
                new TimeResponse(effective, paused, total == 0 ? 0L : Math.round(effective / (double) total)),
                byDifficulty(stats),
                groups(stats, StatDimension.DISCIPLINE, disciplineNames),
                groups(stats, StatDimension.TOPIC, topicNames)
        );
    }

    public static AttemptSummaryResponse toSummary(
            Attempt attempt,
            List<AttemptStat> stats,
            List<String> disciplines,
            List<String> topics
    ) {

        requireFinished(attempt);

        int total = attempt.getTotalCount();
        int correct = attempt.getCorrectCount();

        return new AttemptSummaryResponse(
                attempt.getId(),
                attempt.getFinishedAt(),
                attempt.getOrigin(),
                attempt.getDifficultyChoice(),
                attempt.getRequestedQuantity(),
                correct,
                total,
                PerformanceMath.percent(correct, total),
                attempt.getEffectiveSeconds(),
                disciplines,
                topics,
                byDifficulty(stats)
        );
    }

    /** Sempre devolve EASY, MEDIUM e HARD, nessa ordem, mesmo sem respostas em um nível. */
    public static List<DifficultyStatResponse> byDifficulty(List<AttemptStat> stats) {

        return Arrays.stream(QuestionDifficulty.values())
                .map(difficulty -> {

                    AttemptStat stat = stats.stream()
                            .filter(item -> item.getDimension() == StatDimension.DIFFICULTY
                                    && item.getDifficulty() == difficulty)
                            .findFirst()
                            .orElse(null);

                    int total = stat == null ? 0 : stat.getTotal();
                    int correct = stat == null ? 0 : stat.getCorrect();

                    return new DifficultyStatResponse(
                            difficulty,
                            correct,
                            total,
                            PerformanceMath.percent(correct, total),
                            PerformanceMath.reliable(total)
                    );
                })
                .toList();
    }

    private static List<GroupStatResponse> groups(
            List<AttemptStat> stats,
            StatDimension dimension,
            Map<Long, String> names
    ) {

        return stats.stream()
                .filter(stat -> stat.getDimension() == dimension)
                .map(stat -> new GroupStatResponse(
                        stat.getRefId(),
                        names.getOrDefault(stat.getRefId(), UNKNOWN_NAME),
                        stat.getCorrect(),
                        stat.getTotal(),
                        PerformanceMath.percent(stat.getCorrect(), stat.getTotal()),
                        PerformanceMath.reliable(stat.getTotal())
                ))
                .sorted(Comparator.comparing(GroupStatResponse::name))
                .toList();
    }

    private static void requireFinished(Attempt attempt) {

        if (attempt.getStatus() != AttemptStatus.FINISHED
                || attempt.getTotalCount() == null
                || attempt.getCorrectCount() == null
                || attempt.getEffectiveSeconds() == null) {
            throw new IllegalStateException("Result is only available for finished attempts");
        }
    }
}