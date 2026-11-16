package com.studyflow.AI.dto.enem;

import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record GeneratePracticeRequest(

        EnemArea area,

        String topic,

        Integer year,

        QuestionDifficulty difficulty,

        @Min(
                value = 1,
                message = "Quantity must be at least 1"
        )
        @Max(
                value = 30,
                message = "Quantity cannot exceed 30"
        )
        Integer quantity

) {
}