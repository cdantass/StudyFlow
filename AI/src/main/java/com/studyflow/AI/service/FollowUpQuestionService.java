package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.dto.quiz.FollowUpQuestionResponse;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.ia.AiJson;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.QuizQuestionRepository;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FollowUpQuestionService {

    private static final String[] OPTION_KEYS = {
            "optionA", "optionB", "optionC", "optionD", "optionE"
    };

    private final QuizQuestionRepository repository;

    private final OllamaService ollamaService;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.quiz.followup",
            contextualName = "follow-up-question"
    )
    public FollowUpQuestionResponse generate(
            Long questionId
    ) {

        QuizQuestion originalQuestion =
                repository.findById(questionId)
                        .orElseThrow(() -> new NotFoundException("Question not found"));

        ownershipService.validateOwner(
                originalQuestion.getSession().getSubject().getId()
        );

        String prompt = """
                Você é um elaborador de questões no estilo do ENEM.

                O aluno errou uma questão sobre:

                %s

                Questão original:

                %s

                Gere UMA NOVA questão, do mesmo nível e assunto, com texto-base ou situação
                contextualizada, exatamente 5 alternativas (A a E) diferentes entre si,
                uma única correta e distratores plausíveis.

                Retorne APENAS JSON:

                {
                  "topic":"...",
                  "question":"...",
                  "optionA":"...",
                  "optionB":"...",
                  "optionC":"...",
                  "optionD":"...",
                  "optionE":"...",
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
                generated.get("optionE").trim(),
                correctAnswer
        );
    }

    private void validateGeneratedQuestion(Map<String, String> generated) {

        requireFilled(generated, "question");
        requireFilled(generated, "correctAnswer");

        Set<String> distinct = new HashSet<>();

        for (String key : OPTION_KEYS) {
            requireFilled(generated, key);

            if (!distinct.add(generated.get(key).trim().toLowerCase(Locale.ROOT))) {
                throw new AiResponseException(
                        "A IA retornou alternativas repetidas"
                );
            }
        }

        String correctAnswer =
                generated.get("correctAnswer").trim().toUpperCase(Locale.ROOT);

        if (!AdaptiveQuizService.VALID_ANSWERS.contains(correctAnswer)) {
            throw new AiResponseException(
                    "A IA retornou uma alternativa correta inválida"
            );
        }
    }

    private void requireFilled(Map<String, String> generated, String key) {
        String value = generated.get(key);

        if (value == null || value.isBlank()) {
            throw new AiResponseException(
                    "A IA retornou uma questão incompleta (faltou: " + key + ")"
            );
        }
    }
}