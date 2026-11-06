package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.dto.quiz.FollowUpQuestionResponse;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.ia.AiJson;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.AiResponseException;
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

    public FollowUpQuestionResponse generate(Long questionId) {

        QuizQuestion question =
                repository.findById(questionId)
                        .orElseThrow(() -> new NotFoundException("Question not found"));

        String prompt = """
                O aluno errou uma questão sobre:

                %s

                Questão original:

                %s

                Gere UMA NOVA questão, em português,
                do mesmo nível e assunto.

                Retorne APENAS JSON válido, sem texto antes ou depois:

                {
                  "topic":"...",
                  "question":"...",
                  "optionA":"...",
                  "optionB":"...",
                  "optionC":"...",
                  "optionD":"...",
                  "correctAnswer":"A"
                }
                """.formatted(question.getTopic(), question.getQuestion());

        Map<String, String> generated = AiJson.parse(
                ollamaService.generate(prompt),
                new TypeReference<>() {
                }
        );

        for (String key : new String[]{"question", "optionA", "optionB",
                "optionC", "optionD", "correctAnswer"}) {
            String value = generated.get(key);
            if (value == null || value.isBlank()) {
                throw new AiResponseException(
                        "A IA retornou uma questão incompleta (faltou: " + key + ")"
                );
            }
        }

        return new FollowUpQuestionResponse(
                generated.get("topic"),
                generated.get("question"),
                generated.get("optionA"),
                generated.get("optionB"),
                generated.get("optionC"),
                generated.get("optionD"),
                generated.get("correctAnswer").trim().substring(0, 1).toUpperCase()
        );
    }
}