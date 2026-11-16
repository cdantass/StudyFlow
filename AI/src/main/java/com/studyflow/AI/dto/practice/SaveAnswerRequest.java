package com.studyflow.AI.dto.practice;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SaveAnswerRequest(

        @NotBlank(message = "Selected label is required")
        @Pattern(regexp = "^[A-Ea-e]$", message = "Selected label must be A, B, C, D or E")
        String selectedLabel,

        /** Segundos gastos na questão desde o último salvamento (o backend limita o valor). */
        @Min(value = 0, message = "Time spent cannot be negative")
        @Max(value = 3600, message = "Time spent is too large")
        Integer timeSpentDeltaSeconds

) {
}