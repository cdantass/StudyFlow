package com.studyflow.AI.service;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import com.studyflow.AI.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudyMaterialService {

    private final StudyMaterialRepository repository;
    private final SubjectRepository subjectRepository;
    private final FileStorageService fileStorageService;
    private final PdfTextExtractorService pdfTextExtractorService;
    private final MaterialChunkService materialChunkService;

    @Transactional
    public MaterialResponse register(
            Long userId,
            Long subjectId,
            MultipartFile file
    ) {

        Subject subject = subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String filePath = fileStorageService.save(file);

        String extractedText = "";

        if ("application/pdf".equals(file.getContentType())) {

            extractedText = pdfTextExtractorService
                    .extractText(filePath);
        }

        StudyMaterial studyMaterial = new StudyMaterial(
                subject,
                file.getOriginalFilename(),
                filePath,
                file.getContentType(),
                extractedText
        );

        StudyMaterial savedMaterial =
                repository.save(studyMaterial);

        materialChunkService
                .createChunks(savedMaterial);

        return new MaterialResponse(studyMaterial);
    }

    public MaterialResponse findById(
            Long userId,
            Long subjectId,
            Long materialId
    ) {

        subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        StudyMaterial studyMaterial = repository
                .findByIdAndSubjectId(materialId, subjectId)
                .orElseThrow(
                        () -> new NotFoundException("Material not found")
                );

        return new MaterialResponse(studyMaterial);
    }

    public List<MaterialResponse> findAll(
            Long userId,
            Long subjectId
    ) {

        subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        return repository.findAllBySubjectId(subjectId)
                .stream()
                .map(MaterialResponse::new)
                .collect(Collectors.toList());

    }

    @Transactional
    public void delete(
            Long userId,
            Long subjectId,
            Long materialId
    ) {

        subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        StudyMaterial studyMaterial = repository
                .findByIdAndSubjectId(materialId, subjectId)
                .orElseThrow(
                        () -> new NotFoundException("Material not found")
                );

        repository.delete(studyMaterial);
    }
}