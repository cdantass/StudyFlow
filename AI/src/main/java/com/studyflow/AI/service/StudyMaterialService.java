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

        Subject subject = findSubject(userId, subjectId);

        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String filePath = fileStorageService.save(file);

        String extractedText = "";

        if ("application/pdf".equalsIgnoreCase(file.getContentType())) {
            try {
                extractedText = pdfTextExtractorService.extractText(filePath);
            } catch (RuntimeException exception) {
                fileStorageService.delete(filePath);
                throw exception;
            }

            if (extractedText == null || extractedText.isBlank()) {
                fileStorageService.delete(filePath);
                throw new IllegalArgumentException(
                        "The PDF contains no extractable text. Scanned PDFs are not supported yet."
                );
            }
        }

        StudyMaterial studyMaterial = new StudyMaterial(
                subject,
                file.getOriginalFilename(),
                filePath,
                file.getContentType(),
                extractedText
        );

        repository.save(studyMaterial);
        materialChunkService.createChunks(studyMaterial);

        return new MaterialResponse(studyMaterial);
    }

    public MaterialResponse findById(
            Long userId,
            Long subjectId,
            Long materialId
    ) {
        findSubject(userId, subjectId);

        return new MaterialResponse(findMaterial(materialId, subjectId));
    }

    public List<MaterialResponse> findAll(Long userId, Long subjectId) {

        findSubject(userId, subjectId);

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
        findSubject(userId, subjectId);

        StudyMaterial studyMaterial = findMaterial(materialId, subjectId);

        String filePath = studyMaterial.getFilePath();

        repository.delete(studyMaterial);

        fileStorageService.delete(filePath);
    }

    private Subject findSubject(Long userId, Long subjectId) {
        return subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(() -> new NotFoundException("Subject not found"));
    }

    private StudyMaterial findMaterial(Long materialId, Long subjectId) {
        return repository
                .findByIdAndSubjectId(materialId, subjectId)
                .orElseThrow(() -> new NotFoundException("Material not found"));
    }
}