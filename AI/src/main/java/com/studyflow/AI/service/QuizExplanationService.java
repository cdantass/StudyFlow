package com.studyflow.AI.service;

import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.ia.ContextLimiter;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuizExplanationService {

    private static final int MAX_CONTEXT_CHARS = 8_000;

    private final SemanticSearchService semanticSearchService;

    private final OllamaService ollamaService;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.quiz.explanation",
            contextualName = "quiz-explanation"
    )
    public String explain(
            QuizQuestion question
    ) {

        ownershipService.validateOwner(
                question.getSession()
                        .getSubject()
                        .getId()
        );

        List<MaterialChunk> chunks =
                semanticSearchService.searchBySubject(
                        question.getSession()
                                .getSubject()
                                .getId(),
                        question.getQuestion()
                );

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

                Utilizando apenas o contexto abaixo,
                explique por que a alternativa correta é %s) %s.

                QUESTÃO:

                %s

                CONTEXTO:

                %s
                """
                .formatted(
                        question.getCorrectAnswer(),
                        correctText(question),
                        question.getQuestion(),
                        context
                );

        return ollamaService.generate(
                prompt
        );
    }

    private String correctText(
            QuizQuestion question
    ) {

        return switch (
                String.valueOf(
                        question.getCorrectAnswer()
                ).toUpperCase()
                ) {

            case "A" -> question.getOptionA();

            case "B" -> question.getOptionB();

            case "C" -> question.getOptionC();

            case "D" -> question.getOptionD();

            case "E" -> question.getOptionE();

            default -> "";
        };
    }
}