package com.studyflow.AI.dto.quiz;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SubmitAnswerRequest(
        @NotBlank(message = "answer is required")
        @Pattern(regexp = "(?i)[A-D]", message = "answer must be A, B, C or D")
        String answer
) {
}
