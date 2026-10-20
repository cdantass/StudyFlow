package com.studyflow.AI.dto.subject;

import jakarta.validation.constraints.NotBlank;

public record UpdateSubject(@NotBlank(message = "Title is required") String title) {
}
