package com.studyflow.AI.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MaterialQuestionRequest(
        @NotBlank(message = "question is required")
        @Size(max = 2000, message = "question must not exceed 2000 characters")
        String question
) {
}
