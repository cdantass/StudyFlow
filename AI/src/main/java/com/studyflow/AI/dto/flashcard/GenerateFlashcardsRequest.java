package com.studyflow.AI.dto.flashcard;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record GenerateFlashcardsRequest(
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 30, message = "quantity must not exceed 30")
        Integer quantity,

        @Size(max = 200, message = "topic must not exceed 200 characters")
        String topic
) {
}