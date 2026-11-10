package com.studyflow.AI.dto.chat;

import jakarta.validation.constraints.NotNull;

public record CreateChatSessionRequest(
        @NotNull(message = "subjectId is required")
        Long subjectId
) {
}
