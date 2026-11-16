package com.studyflow.AI.infra.exception;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
        LocalDateTime timestamp,
        Integer status,
        String error,
        String message,
        String code,
        Map<String, Object> details
) {

    public ErrorResponse(
            LocalDateTime timestamp,
            Integer status,
            String error,
            String message
    ) {
        this(timestamp, status, error, message, null, null);
    }
}