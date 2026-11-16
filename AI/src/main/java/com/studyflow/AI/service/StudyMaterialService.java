package com.studyflow.AI.service;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyMaterialService {

    private final StudyMaterialRepository repository;

    private final SubjectOwnershipService ownershipService;

    private final FileStorageService fileStorageService;

    private final PdfTextExtractorService pdfTextExtractorService;

    private final MaterialChunkService materialChunkService;

    private final PdfValidatorService pdfValidatorService;

    /**
     * Sem @Transactional de propósito: a indexação chama o Ollama uma vez por chunk e pode levar
     * minutos; uma transação aberta nesse tempo prende uma conexão do pool. Em vez disso há
     * compensação manual: se algo falhar depois de salvar, remove o registro e o arquivo.
     */
    @Observed(
            name = "studyflow.material.upload",
            contextualName = "upload-material"
    )
    public MaterialResponse register(
            Long subjectId,
            MultipartFile file
    ) {

        Subject subject = ownershipService.validateOwner(subjectId);

        pdfValidatorService.validate(file);

        // Valida o tipo ANTES de gravar em disco.
        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new IllegalArgumentException("Only PDF files are allowed");
        }

        String filePath = fileStorageService.save(file);

        StudyMaterial material = null;

        try {

            String extractedText = pdfTextExtractorService.extractText(filePath);

            if (extractedText == null || extractedText.isBlank()) {
                throw new IllegalArgumentException(
                        "The PDF contains no extractable text"
                );
            }

            material = repository.save(
                    new StudyMaterial(
                            subject,
                            file.getOriginalFilename(),
                            filePath,
                            file.getContentType(),
                            extractedText
                    )
            );

            materialChunkService.createChunks(material);

            return new MaterialResponse(material);

        } catch (RuntimeException exception) {

            if (material != null && material.getId() != null) {
                try {
                    repository.deleteById(material.getId());
                } catch (RuntimeException cleanup) {
                    exception.addSuppressed(cleanup);
                }
            }

            fileStorageService.delete(filePath);

            throw exception;
        }
    }

    @Observed(
            name = "studyflow.material.find",
            contextualName = "find-material"
    )
    public MaterialResponse findById(
            Long subjectId,
            Long materialId
    ) {

        Subject subject = ownershipService.validateOwner(subjectId);

        return new MaterialResponse(
                findMaterial(materialId, subject.getId())
        );
    }

    public List<MaterialResponse> findAll(Long subjectId) {

        Subject subject = ownershipService.validateOwner(subjectId);

        return repository
                .findAllBySubjectId(subject.getId())
                .stream()
                .map(MaterialResponse::new)
                .toList();
    }

    @Transactional
    public void delete(
            Long subjectId,
            Long materialId
    ) {

        Subject subject = ownershipService.validateOwner(subjectId);

        StudyMaterial material = findMaterial(materialId, subject.getId());

        String filePath = material.getFilePath();

        repository.delete(material);

        fileStorageService.delete(filePath);
    }

    private StudyMaterial findMaterial(
            Long materialId,
            Long subjectId
    ) {

        return repository
                .findByIdAndSubjectId(materialId, subjectId)
                .orElseThrow(() -> new NotFoundException("Material not found"));
    }
}