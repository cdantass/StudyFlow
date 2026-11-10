package com.studyflow.AI.dto.tutor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TutorRequest(
        @NotNull(message = "userId is required") Long userId,
        @NotNull(message = "subjectId is required") Long subjectId,
        @NotBlank(message = "message is required") String message
) {
}
