package com.studyflow.AI.dto.enem;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AnswerQuestionRequest(

        @NotBlank(
                message = "Answer is required"
        )
        @Pattern(
                regexp = "^[A-Ea-e]$",
                message = "Answer must be A, B, C, D or E"
        )
        String answer

) {
}