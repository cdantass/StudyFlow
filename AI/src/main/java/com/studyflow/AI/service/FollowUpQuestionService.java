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

    private static final Set<String> VALID_ANSWERS = Set.of("A", "B", "C", "D");

    private final QuizQuestionRepository repository;

    private final OllamaService ollamaService;

    private final SubjectOwnershipService ownershipService;

    public FollowUpQuestionResponse generate(Long questionId) {

        QuizQuestion originalQuestion =
                repository.findById(questionId)
                        .orElseThrow(() -> new NotFoundException("Question not found"));

        ownershipService.validateOwner(
                originalQuestion.getSession().getSubject().getId()
        );

        String prompt = """
                O aluno errou uma questão sobre:

                %s

                Questão original:

                %s

                Gere UMA NOVA questão,
                do mesmo nível e assunto.

                Retorne APENAS JSON:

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
                        originalQuestion.getTopic(),
                        originalQuestion.getQuestion()
                );

        Map<String, String> generated =
                AiJson.parse(
                        ollamaService.generate(prompt),
                        new TypeReference<Map<String, String>>() {}
                );

        validateGeneratedQuestion(generated);

        String correctAnswer =
                generated.get("correctAnswer").trim().toUpperCase(Locale.ROOT);

        // Não é gravada: o frontend corrige localmente e informa que "não conta no desempenho".
        // Antes ela era salva na mesma sessão do quiz, sem resposta, e deixava
        // total_questions inconsistente com as perguntas da sessão.
        String topic =
                generated.get("topic") == null || generated.get("topic").isBlank()
                        ? originalQuestion.getTopic()
                        : generated.get("topic").trim();

        return new FollowUpQuestionResponse(
                topic,
                generated.get("question").trim(),
                generated.get("optionA").trim(),
                generated.get("optionB").trim(),
                generated.get("optionC").trim(),
                generated.get("optionD").trim(),
                correctAnswer
        );
    }

    private void validateGeneratedQuestion(Map<String, String> generated) {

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

        String correctAnswer =
                generated.get("correctAnswer").trim().toUpperCase(Locale.ROOT);

        if (!VALID_ANSWERS.contains(correctAnswer)) {
            throw new AiResponseException(
                    "A IA retornou uma alternativa correta inválida"
            );
        }
    }
}