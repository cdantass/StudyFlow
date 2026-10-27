package com.studyflow.AI.service;

import com.studyflow.AI.dto.summary.SummaryResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Summary;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.repository.StudyMaterialRepository;
import com.studyflow.AI.repository.SummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SummaryService {

    private final SummaryRepository summaryRepository;

    private final StudyMaterialRepository studyMaterialRepository;

    private final OllamaService ollamaService;

    @Transactional
    public SummaryResponse generate(Long materialId) {

        StudyMaterial material =
                studyMaterialRepository
                        .findById(materialId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Material not found"
                                )
                        );

        String summaryText =
                ollamaService.generateSummary(
                        material.getExtractedText()
                );

        Summary summary =
                new Summary(
                        material,
                        summaryText
                );

        summaryRepository.save(summary);

        return new SummaryResponse(summary);
    }

    public List<SummaryResponse> findAll(
            Long materialId
    ) {
        return summaryRepository
                .findAllByStudyMaterialId(materialId)
                .stream()
                .map(SummaryResponse::new)
                .collect(Collectors.toList());
    }
}