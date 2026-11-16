package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionOrigin;

import java.time.Instant;
import java.util.List;

/** Resultado: só existe para tentativas FINISHED. byDifficulty sempre traz as 3 dificuldades. */
public record AttemptResultResponse(

        Long attemptId,

        QuestionOrigin origin,

        DifficultyChoice difficultyChoice,

        Instant startedAt,

        Instant finishedAt,

        TotalsResponse totals,

        TimeResponse time,

        List<DifficultyStatResponse> byDifficulty,

        List<GroupStatResponse> byDiscipline,

        List<GroupStatResponse> byTopic

) {
}