package com.studyflow.AI.dto.StudyMaterials;

import com.studyflow.AI.entity.StudyMaterial;

import java.time.LocalDateTime;

public record MaterialResponse(
        Long id,
        Long subjectId,
        String fileName,
        String filePath,
        String contentType,
        LocalDateTime uploadDate,
        String extractedText
) {

    public MaterialResponse(StudyMaterial material) {
        this(
                material.getId(),
                material.getSubject().getId(),
                material.getFileName(),
                material.getFilePath(),
                material.getContentType(),
                material.getUploadDate(),
                material.getExtractedText()
        );
    }
}
