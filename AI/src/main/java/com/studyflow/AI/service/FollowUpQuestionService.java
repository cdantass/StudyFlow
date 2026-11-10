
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

import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FollowUpQuestionService {

    private static final Set<String> VALID_ANSWERS =
            Set.of("A", "B", "C", "D");

    private final QuizQuestionRepository repository;
    private final OllamaService ollamaService;

    public FollowUpQuestionResponse generate(Long questionId) {
        QuizQuestion question = repository.findById(questionId)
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
                """.formatted(
                question.getTopic(),
                question.getQuestion()
        );

        Map<String, String> generated = AiJson.parse(
                ollamaService.generate(prompt),
                new TypeReference<>() {}
        );

        for (String key : new String[]{
                "question",
                "optionA",
                "optionB",
                "optionC",
                "optionD",
                "correctAnswer"
        }) {
            String value = generated.get(key);

            if (value == null || value.isBlank()) {
                throw new AiResponseException(
                        "A IA retornou uma questão incompleta (faltou: " + key + ")"
                );
            }
        }

        String correctAnswer = generated.get("correctAnswer")
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!VALID_ANSWERS.contains(correctAnswer)) {
            throw new AiResponseException(
                    "A IA retornou uma alternativa correta inválida"
            );
        }

        return new FollowUpQuestionResponse(
                generated.get("topic") == null
                        ? null
                        : generated.get("topic").trim(),
                generated.get("question").trim(),
                generated.get("optionA").trim(),
                generated.get("optionB").trim(),
                generated.get("optionC").trim(),
                generated.get("optionD").trim(),
                correctAnswer
        );
    }
}
