package com.studyflow.AI.dto.quiz;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GenerateAdaptiveQuizRequest(
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 20, message = "quantity must not exceed 20")
        Integer quantity,

        @Pattern(regexp = "(?i)EASY|MEDIUM|HARD", message = "difficulty must be EASY, MEDIUM or HARD")
        String difficulty,

        // Opcional. Ex.: "Funções do 1º grau". Sem material, o modelo usa o próprio conhecimento.
        @Size(max = 200, message = "topic must not exceed 200 characters")
        String topic
) {
}