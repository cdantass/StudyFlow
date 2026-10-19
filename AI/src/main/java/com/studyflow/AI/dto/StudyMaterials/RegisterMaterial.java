package com.studyflow.AI.dto.StudyMaterials;

import com.studyflow.AI.entity.Subject;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record RegisterMaterial(Long subjectId, @NotBlank(message = "FileName is required") String fileName,
                               @NotBlank(message = "FilePath is required") String filePath,
                               @NotBlank(message = "ContentType is required") String contentType,
                               @NotNull(message = "UploadDate is required") LocalDateTime uploadDate
                               ) {

}
