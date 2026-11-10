package com.studyflow.AI.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

public record GenerateAdaptiveQuizRequest(
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 20, message = "quantity must not exceed 20")
        Integer quantity,

        @Pattern(regexp = "(?i)EASY|MEDIUM|HARD", message = "difficulty must be EASY, MEDIUM or HARD")
        String difficulty
) {
}
