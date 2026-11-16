package com.studyflow.AI.dto.study;

import com.studyflow.AI.entity.enums.ReportReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReportRequest(

        @NotNull(message = "Reason is required")
        ReportReason reason,

        @Size(max = 1000, message = "Comment must have at most 1000 characters")
        String comment,

        /** Opcional: tentativa em que o aluno viu o problema. */
        Long attemptId

) {
}