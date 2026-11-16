package com.studyflow.AI.dto.study;

import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;

import java.time.Instant;

public record FavoriteItemResponse(
        Long questionId,
        EnemArea area,
        QuestionDifficulty difficulty,
        String preview,
        Instant favoritedAt
) {
}