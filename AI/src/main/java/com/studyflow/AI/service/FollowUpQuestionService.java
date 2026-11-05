package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyflow.AI.dto.quiz.FollowUpQuestionResponse;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.QuizQuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class FollowUpQuestionService {

    private final QuizQuestionRepository repository;

    private final OllamaService ollamaService;

    public FollowUpQuestionResponse generate(
            Long questionId
    ) {

        QuizQuestion question =
                repository.findById(questionId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Question not found"
                                )
                        );

        String prompt = """
                O aluno errou uma questão sobre:

                %s

                Questão original:

                %s

                Gere UMA NOVA questão
                do mesmo nível e assunto.

                Retorne apenas JSON:

                {
                  "topic":"...",
                  "question":"...",
                  "optionA":"...",
                  "optionB":"...",
                  "optionC":"...",
                  "optionD":"...",
                  "correctAnswer":"A"
                }
                """
                .formatted(
                        question.getTopic(),
                        question.getQuestion()
                );

        // usar ObjectMapper igual ao AdaptiveQuizService

        String response =
                ollamaService.generate(
                        prompt
                );

        ObjectMapper mapper =
                new ObjectMapper();

        try {

            Map<String, String> generated =
                    mapper.readValue(
                            response,
                            new TypeReference<>() {}
                    );

            return new FollowUpQuestionResponse(
                    generated.get("topic"),
                    generated.get("question"),
                    generated.get("optionA"),
                    generated.get("optionB"),
                    generated.get("optionC"),
                    generated.get("optionD"),
                    generated.get("correctAnswer")
            );

        } catch (Exception e) {

            throw new RuntimeException(
                    "Error generating follow-up question",
                    e
            );
        }
    }
}