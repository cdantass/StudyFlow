package com.studyflow.AI.service;

import com.studyflow.AI.dto.chat.MaterialAnswerResponse;
import com.studyflow.AI.dto.chat.MaterialQuestionRequest;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagService {

    private static final int MAX_CONTEXT_CHARS = 8_000;

    private final SemanticSearchService semanticSearchService;

    private final OllamaService ollamaService;

    private final StudyMaterialRepository materialRepository;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.rag.ask",
            contextualName = "rag-search"
    )
    public MaterialAnswerResponse ask(
            Long materialId,
            MaterialQuestionRequest request
    ) {

        StudyMaterial material =
                materialRepository.findById(materialId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Material not found"
                                )
                        );

        ownershipService.validateOwner(
                material.getSubject()
                        .getId()
        );

        List<MaterialChunk> chunks =
                semanticSearchService.search(
                        materialId,
                        request.question()
                );

        if (chunks.isEmpty()) {

            throw new NotFoundException(
                    "This material does not contain indexed content"
            );
        }

        String context =
                ContextLimiter.truncate(
                        chunks.stream()
                                .map(
                                        MaterialChunk::getContent
                                )
                                .collect(
                                        Collectors.joining(
                                                "\n\n"
                                        )
                                ),
                        MAX_CONTEXT_CHARS
                );

        String prompt = """
                Você é um tutor especializado.

                Responda em português.

                Utilize APENAS o contexto abaixo.

                CONTEXTO:

                %s

                PERGUNTA:

                %s

                Caso a resposta não esteja no contexto,
                informe claramente que ela não foi encontrada
                no material enviado.
                """
                .formatted(
                        context,
                        request.question()
                );

        String answer =
                ollamaService.generate(
                        prompt
                );

        return new MaterialAnswerResponse(
                answer
        );
    }
}