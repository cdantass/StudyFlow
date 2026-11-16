package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.AttemptStatus;
import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionOrigin;

import java.time.Instant;
import java.util.List;

/**
 * Estado da tentativa, sem conteúdo de questões. O frontend reconstrói o cronômetro
 * a partir de serverTime + elapsedSeconds (não depende de estado local).
 */
public record AttemptStateResponse(

        Long id,

        AttemptStatus status,

        QuestionOrigin origin,

        DifficultyChoice difficultyChoice,

        int quantity,

        int answeredCount,

        Instant serverTime,

        Instant startedAt,

        Instant pausedAt,

        long totalPausedSeconds,

        long elapsedSeconds,

        List<TopicRefResponse> topics,

        List<AttemptQuestionNavItem> questions

) {
}