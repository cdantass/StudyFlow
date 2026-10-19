package com.studyflow.AI.dto.subject;

import com.studyflow.AI.entity.User;
import jakarta.validation.constraints.NotBlank;

public record RegisterSubject(Long id, User user, @NotBlank(message = "Title is required") String title) {
}
