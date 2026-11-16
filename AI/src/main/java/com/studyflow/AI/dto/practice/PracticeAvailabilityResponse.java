package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.DifficultyChoice;

/** Resposta da pré-checagem: nunca troca a dificuldade em silêncio, só sugere a mista. */
public record PracticeAvailabilityResponse(

        boolean canStart,

        int requestedQuantity,

        DifficultyChoice difficulty,

        int availableForChoice,

        DifficultyCounts availableByDifficulty,

        boolean canStartMixed,

        int availableMixed

) {
}