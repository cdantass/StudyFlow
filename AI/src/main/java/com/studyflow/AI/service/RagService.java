package com.studyflow.AI.service;

import com.studyflow.AI.dto.chat.MaterialAnswerResponse;
import com.studyflow.AI.dto.chat.MaterialQuestionRequest;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.ia.OllamaService;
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

    public MaterialAnswerResponse ask(
            Long materialId,
            MaterialQuestionRequest request
    ) {

        List<MaterialChunk> chunks =
                semanticSearchService.search(materialId, request.question());

        if (chunks.isEmpty()) {
            return new MaterialAnswerResponse(
                    "Este material ainda não possui conteúdo indexado para responder."
            );
        }

        String context = ContextLimiter.truncate(
                chunks.stream()
                        .map(MaterialChunk::getContent)
                        .collect(Collectors.joining("\n\n")),
                MAX_CONTEXT_CHARS
        );

        String prompt = """
                Você é um tutor especializado. Responda em português.

                Utilize APENAS o contexto abaixo.

                CONTEXTO:

                %s

                PERGUNTA:

                %s

                Caso a resposta não esteja no contexto,
                informe que ela não foi encontrada no material.
                """.formatted(context, request.question());

        return new MaterialAnswerResponse(ollamaService.generate(prompt));
    }
}