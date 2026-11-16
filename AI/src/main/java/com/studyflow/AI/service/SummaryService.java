package com.studyflow.AI.service;

import com.studyflow.AI.dto.summary.SummaryResponse;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Summary;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import com.studyflow.AI.repository.SummaryRepository;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SummaryService {

    private static final int MAX_CHARS = 12_000;

    private final SummaryRepository summaryRepository;

    private final StudyMaterialRepository studyMaterialRepository;

    private final OllamaService ollamaService;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.summary.generate",
            contextualName = "generate-summary"
    )
    public SummaryResponse generate(
            Long materialId
    ) {

        StudyMaterial material =
                studyMaterialRepository.findById(materialId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Material not found"
                                )
                        );

        ownershipService.validateOwner(
                material.getSubject()
                        .getId()
        );

        String text =
                material.getExtractedText();

        if (
                text == null
                        || text.isBlank()
        ) {

            throw new IllegalArgumentException(
                    "Material has no extracted text"
            );
        }

        Summary summary =
                new Summary(
                        material,
                        summarize(text)
                );

        summaryRepository.save(
                summary
        );

        return new SummaryResponse(
                summary
        );
    }

    public List<SummaryResponse> findAll(
            Long materialId
    ) {

        StudyMaterial material =
                studyMaterialRepository.findById(materialId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Material not found"
                                )
                        );

        ownershipService.validateOwner(
                material.getSubject()
                        .getId()
        );

        return summaryRepository
                .findAllByStudyMaterialId(
                        materialId
                )
                .stream()
                .map(
                        SummaryResponse::new
                )
                .toList();
    }

    private String summarize(
            String text
    ) {

        if (
                text.length()
                        <= MAX_CHARS
        ) {

            return ollamaService
                    .generateSummary(text);
        }

        List<String> partials =
                new ArrayList<>();

        for (
                int i = 0;
                i < text.length();
                i += MAX_CHARS
        ) {

            partials.add(
                    ollamaService.generateSummary(
                            text.substring(
                                    i,
                                    Math.min(
                                            text.length(),
                                            i + MAX_CHARS
                                    )
                            )
                    )
            );
        }

        String combined =
                String.join(
                        "\n\n",
                        partials
                );

        if (
                combined.length()
                        >= text.length()
        ) {

            return ollamaService.generateSummary(
                    ContextLimiter.truncate(
                            combined,
                            MAX_CHARS
                    )
            );
        }

        return summarize(combined);
    }
}