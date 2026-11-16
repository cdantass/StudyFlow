package com.studyflow.AI.dto.study;

import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.ReviewStatus;

import java.time.Instant;

public record ReviewItemResponse(
        Long questionId,
        EnemArea area,
        QuestionDifficulty difficulty,
        String preview,
        ReviewStatus status,
        int wrongCount,
        Instant lastWrongAt,
        Instant reviewedAt
) {
}