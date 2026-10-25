package com.studyflow.AI.dto.summary;

import com.studyflow.AI.entity.Summary;

import java.time.LocalDateTime;

public record SummaryResponse(

        Long id,

        Long materialId,

        String content,

        LocalDateTime createdAt

) {

    public SummaryResponse(Summary summary) {
        this(
                summary.getId(),
                summary.getStudyMaterial().getId(),
                summary.getContent(),
                summary.getCreatedAt()
        );
    }
}