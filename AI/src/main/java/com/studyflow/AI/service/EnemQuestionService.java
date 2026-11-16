package com.studyflow.AI.service;

import com.studyflow.AI.dto.enem.*;
import com.studyflow.AI.entity.EnemQuestion;
import com.studyflow.AI.entity.EnemQuestionAttempt;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.EnemQuestionAttemptRepository;
import com.studyflow.AI.repository.EnemQuestionRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnemQuestionService {

    private static final int DEFAULT_QUANTITY = 10;
    private static final int MAX_QUANTITY = 30;

    private final EnemQuestionRepository questionRepository;

    private final EnemQuestionAttemptRepository attemptRepository;

    private final EnemQuestionAttemptPersistenceService
            persistenceService;

    private final CurrentUserService currentUserService;

    private final OllamaService ollamaService;

    public List<QuestionResponse> generatePractice(
            GeneratePracticeRequest request
    ) {

        int quantity =
                request.quantity() == null
                        ? DEFAULT_QUANTITY
                        : Math.max(
                        1,
                        Math.min(
                                request.quantity(),
                                MAX_QUANTITY
                        )
                );

        return questionRepository
                .findPracticeQuestions(
                        request.area(),
                        request.topic(),
                        request.year(),
                        request.difficulty(),
                        quantity
                )
                .stream()
                .map(QuestionResponse::new)
                .collect(Collectors.toList());
    }

    public AnswerQuestionResponse answer(
            Long questionId,
            AnswerQuestionRequest request
    ) {

        User currentUser =
                currentUserService.getCurrentUser();

        EnemQuestion question =
                questionRepository.findById(questionId)
                        .filter(EnemQuestion::getActive)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Question not found"
                                )
                        );

        String userAnswer =
                request.answer()
                        .trim()
                        .toUpperCase(
                                Locale.ROOT
                        );

        String correctAnswer =
                question.getCorrectAnswer()
                        .trim()
                        .toUpperCase(
                                Locale.ROOT
                        );

        boolean correct =
                userAnswer.equals(
                        correctAnswer
                );

        String explanation =
                buildExplanation(
                        question,
                        userAnswer,
                        correct
                );

        EnemQuestionAttempt attempt =
                persistenceService.save(
                        currentUser,
                        question,
                        userAnswer,
                        correct,
                        explanation
                );

        return new AnswerQuestionResponse(
                attempt.getId(),
                question.getId(),
                correct,
                userAnswer,
                correctAnswer,
                explanation,
                question.getTopic()
        );
    }

    public List<QuestionAttemptResponse> findHistory() {

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        return attemptRepository
                .findAllByUserIdOrderByAnsweredAtDesc(
                        currentUserId
                )
                .stream()
                .map(QuestionAttemptResponse::new)
                .collect(Collectors.toList());
    }

    public List<QuestionAttemptResponse> findMistakes() {

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        return attemptRepository
                .findAllByUserIdAndCorrectFalseOrderByAnsweredAtDesc(
                        currentUserId
                )
                .stream()
                .map(QuestionAttemptResponse::new)
                .collect(Collectors.toList());
    }

    private String buildExplanation(
            EnemQuestion question,
            String userAnswer,
            boolean correct
    ) {

        if (
                question.getOfficialExplanation() != null
                        && !question
                        .getOfficialExplanation()
                        .isBlank()
        ) {

            return question.getOfficialExplanation();
        }

        String selectedText =
                getOptionText(
                        question,
                        userAnswer
                );

        String correctText =
                getOptionText(
                        question,
                        question.getCorrectAnswer()
                );

        String prompt = """
                Você é um professor especializado no ENEM.

                Explique a correção da questão abaixo em português,
                de forma objetiva e pedagógica.

                Não altere o gabarito informado.
                Não invente informações que não sejam necessárias.
                Explique por que a alternativa correta está certa.
                Se a resposta do estudante estiver errada,
                explique também o erro da alternativa escolhida.

                QUESTÃO:

                %s

                TEXTO DE APOIO:

                %s

                RESPOSTA DO ESTUDANTE:

                %s) %s

                RESPOSTA CORRETA:

                %s) %s

                RESULTADO:

                %s
                """
                .formatted(
                        question.getStatement(),
                        blankAsDefault(
                                question.getSupportingText(),
                                "Não há texto adicional."
                        ),
                        userAnswer,
                        selectedText,
                        question.getCorrectAnswer(),
                        correctText,
                        correct
                                ? "CORRETO"
                                : "INCORRETO"
                );

        return ollamaService.generate(
                prompt
        );
    }

    private String getOptionText(
            EnemQuestion question,
            String option
    ) {

        return switch (
                option.trim()
                        .toUpperCase(
                                Locale.ROOT
                        )
                ) {

            case "A" -> question.getOptionA();

            case "B" -> question.getOptionB();

            case "C" -> question.getOptionC();

            case "D" -> question.getOptionD();

            case "E" -> question.getOptionE();

            default -> "";
        };
    }

    private String blankAsDefault(
            String value,
            String defaultValue
    ) {

        return value == null || value.isBlank()
                ? defaultValue
                : value;
    }
}