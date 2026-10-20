package com.studyflow.AI.dto.subject;

import jakarta.validation.constraints.NotBlank;

public record RegisterSubject(@NotBlank(message = "Title is required") String title) {
}
