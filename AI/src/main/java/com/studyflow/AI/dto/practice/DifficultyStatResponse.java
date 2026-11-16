package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.QuestionDifficulty;

/** Desempenho em uma dificuldade. percent é null quando total = 0. */
public record DifficultyStatResponse(

        QuestionDifficulty difficulty,

        int correct,

        int total,

        Double percent,

        boolean reliable

) {
}