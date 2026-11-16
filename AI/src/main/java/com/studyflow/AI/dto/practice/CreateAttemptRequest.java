package com.studyflow.AI.dto.practice;

import com.studyflow.AI.entity.enums.DifficultyChoice;
import com.studyflow.AI.entity.enums.QuestionOrigin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateAttemptRequest(

        @NotNull(message = "Origin is required")
        QuestionOrigin origin,

        @NotEmpty(message = "Select at least one topic")
        @Size(max = 20, message = "Select at most 20 topics")
        List<@NotNull(message = "Topic id is required") Long> topicIds,

        @NotNull(message = "Difficulty is required")
        DifficultyChoice difficulty,

        @NotNull(message = "Quantity is required")
        @Min(value = 5, message = "Quantity must be 5, 10, 15 or 20")
        @Max(value = 20, message = "Quantity must be 5, 10, 15 or 20")
        Integer quantity

) {
}