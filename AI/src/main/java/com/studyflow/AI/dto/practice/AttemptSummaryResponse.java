package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionOrigin;

import java.time.Instant;
import java.util.List;

/** Item do histórico de tentativas finalizadas. */
public record AttemptSummaryResponse(

        Long id,

        Instant finishedAt,

        QuestionOrigin origin,

        DifficultyChoice difficultyChoice,

        int quantity,

        int correct,

        int total,

        Double percent,

        long effectiveSeconds,

        List<String> disciplines,

        List<String> topics,

        List<DifficultyStatResponse> byDifficulty

) {
}