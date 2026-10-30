package com.studyflow.AI.service;

import com.studyflow.AI.dto.chat.MaterialAnswerResponse;
import com.studyflow.AI.dto.chat.MaterialQuestionRequest;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.ia.OllamaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RagService {

    private final SemanticSearchService semanticSearchService;

    private final OllamaService ollamaService;

    public MaterialAnswerResponse ask(
            Long materialId,
            MaterialQuestionRequest request
    ) {

        List<MaterialChunk> chunks =
                semanticSearchService.search(
                        materialId,
                        request.question()
                );

        String context =
                chunks.stream()
                        .map(MaterialChunk::getContent)
                        .collect(Collectors.joining("\n\n"));

        String prompt = """
                Você é um tutor especializado.

                Utilize APENAS o contexto abaixo.

                CONTEXTO:

                %s

                PERGUNTA:

                %s

                Caso a resposta não esteja no contexto,
                informe que ela não foi encontrada no material.
                """
                .formatted(
                        context,
                        request.question()
                );

        System.out.println("===== CONTEXT =====");
        System.out.println(context);
        System.out.println("===================");

        String answer =
                ollamaService.generate(
                        prompt
                );

        return new MaterialAnswerResponse(
                answer
        );
    }
}