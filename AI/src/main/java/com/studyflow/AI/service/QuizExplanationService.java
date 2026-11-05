package com.studyflow.AI.service;

import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.ia.OllamaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuizExplanationService {

    private final SemanticSearchService semanticSearchService;

    private final OllamaService ollamaService;

    public String explain(QuizQuestion question) {

        List<MaterialChunk> chunks =
                semanticSearchService.search(
                        question.getSession()
                                .getSubject()
                                .getId(),

                        question.getQuestion()
                );

        String context =
                chunks.stream()
                        .map(MaterialChunk::getContent)
                        .collect(Collectors.joining("\n\n"));

        String prompt = """
                Você é um tutor.

                Utilizando apenas o contexto abaixo,
                explique por que a alternativa correta é %s.

                QUESTÃO:

                %s

                ALTERNATIVA CORRETA:

                %s

                CONTEXTO:

                %s
                """
                .formatted(
                        question.getCorrectAnswer(),
                        question.getQuestion(),
                        question.getCorrectAnswer(),
                        context
                );

        return ollamaService.generate(
                prompt
        );
    }
}