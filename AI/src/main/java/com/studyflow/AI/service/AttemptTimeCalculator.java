package com.studyflow.AI.service;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.enums.AttemptStatus;

import java.time.Duration;
import java.time.Instant;

/**
 * Tempo efetivo de uma tentativa (sem as pausas). O backend é a fonte de verdade.
 * <ul>
 *   <li>em andamento: now - startedAt - totalPausedSeconds</li>
 *   <li>pausada: pausedAt - startedAt - totalPausedSeconds</li>
 *   <li>finalizada/abandonada: finishedAt - startedAt - totalPausedSeconds</li>
 * </ul>
 */
public final class AttemptTimeCalculator {

    private AttemptTimeCalculator() {
    }

    public static long elapsedSeconds(Attempt attempt, Instant now) {

        return elapsedSeconds(
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getPausedAt(),
                attempt.getFinishedAt(),
                attempt.getTotalPausedSeconds() == null ? 0L : attempt.getTotalPausedSeconds(),
                now
        );
    }

    public static long elapsedSeconds(
            AttemptStatus status,
            Instant startedAt,
            Instant pausedAt,
            Instant finishedAt,
            long totalPausedSeconds,
            Instant now
    ) {

        Instant end = switch (status) {
            case IN_PROGRESS -> now;
            case PAUSED -> pausedAt != null ? pausedAt : now;
            case FINISHED, ABANDONED -> finishedAt != null ? finishedAt : now;
        };

        long seconds = Duration.between(startedAt, end).getSeconds() - totalPausedSeconds;

        return Math.max(0L, seconds);
    }
}