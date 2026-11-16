package com.studyflow.AI.dto.study;

import com.studyflow.AI.entity.enums.ReportReason;
import com.studyflow.AI.entity.enums.ReportStatus;

import java.time.Instant;

public record ReportResponse(
        Long id,
        Long questionId,
        ReportReason reason,
        String comment,
        ReportStatus status,
        String adminResponse,
        Instant createdAt,
        Instant handledAt
) {
}