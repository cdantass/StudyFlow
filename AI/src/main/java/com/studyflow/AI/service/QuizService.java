package com.studyflow.AI.service;

import com.studyflow.AI.dto.quiz.QuizAnswerResponse;
import com.studyflow.AI.dto.quiz.QuizResultResponse;
import com.studyflow.AI.dto.quiz.SubmitAnswerRequest;
import com.studyflow.AI.entity.QuizAttempt;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.QuizAttemptRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class QuizService {

    private final QuizExplanationService explanationService;

    private final QuizQuestionRepository questionRepository;

    private final QuizAttemptRepository attemptRepository;

    @Transactional
    public QuizAnswerResponse submitAnswer(
            Long questionId,
            SubmitAnswerRequest request
    ) {

        QuizQuestion question =
                questionRepository.findById(questionId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Question not found"
                                )
                        );

        boolean correct =
                request.answer()
                        .equalsIgnoreCase(
                                question.getCorrectAnswer()
                        );

        QuizAttempt attempt =
                new QuizAttempt();

        attempt.setQuestion(question);

        attempt.setUserAnswer(
                request.answer()
        );

        attempt.setCorrect(
                correct
        );

        attempt.setAnsweredAt(
                LocalDateTime.now()
        );

        attemptRepository.save(
                attempt
        );

        String explanation = null;

        if (!correct) {

            explanation =
                    explanationService.explain(
                            question
                    );
        }

        return new QuizAnswerResponse(
                correct,
                question.getCorrectAnswer(),
                explanation
        );
    }

    public QuizResultResponse getResult(
            Long sessionId
    ) {

        List<QuizAttempt> attempts =
                attemptRepository
                        .findAllByQuestionSessionId(
                                sessionId
                        );

        int total =
                attempts.size();

        int correct =
                (int) attempts.stream()
                        .filter(
                                QuizAttempt::getCorrect
                        )
                        .count();

        double percentage =
                total == 0
                        ? 0
                        : (correct * 100.0) / total;

        return new QuizResultResponse(
                total,
                correct,
                percentage
        );
    }
}