package com.studyflow.AI.dto.chat;

public record ChatMessageResponse(
        Long id,
        String role,
        String content
) {
}