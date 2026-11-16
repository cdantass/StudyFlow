package com.studyflow.AI.service;

import com.studyflow.AI.dto.quiz.QuizAnswerResponse;
import com.studyflow.AI.dto.quiz.QuizResultResponse;
import com.studyflow.AI.dto.quiz.SubmitAnswerRequest;
import com.studyflow.AI.entity.QuizAttempt;
import com.studyflow.AI.entity.QuizQuestion;
import com.studyflow.AI.entity.QuizSession;
import com.studyflow.AI.infra.exception.ConflictException;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.QuizAttemptRepository;
import com.studyflow.AI.repository.QuizQuestionRepository;
import com.studyflow.AI.repository.QuizSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import io.micrometer.observation.annotation.Observed;


import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class QuizService {

    private final QuizExplanationService explanationService;

    private final QuizQuestionRepository questionRepository;

    private final QuizAttemptRepository attemptRepository;

    private final QuizSessionRepository sessionRepository;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.quiz.answer",
            contextualName = "answer-question"
    )
    public QuizAnswerResponse submitAnswer(
            Long questionId,
            SubmitAnswerRequest request
    ) {

        QuizQuestion question =
                questionRepository.findById(questionId)
                        .orElseThrow(() -> new NotFoundException("Question not found"));

        ownershipService.validateOwner(
                question.getSession().getSubject().getId()
        );

        if (attemptRepository.existsByQuestionId(questionId)) {
            throw new ConflictException("This question has already been answered");
        }

        String normalizedAnswer =
                request.answer().trim().toUpperCase(Locale.ROOT);

        boolean correct =
                normalizedAnswer.equalsIgnoreCase(
                        question.getCorrectAnswer().trim()
                );

        String explanation =
                correct ? null : explanationService.explain(question);

        return saveAttempt(question, normalizedAnswer, correct, explanation);
    }

    // Sem @Transactional: era uma chamada interna (this.saveAttempt), que o proxy do Spring ignora.
    // O save() do repositório já é transacional; a unicidade vem do uq_attempt_question.
    private QuizAnswerResponse saveAttempt(
            QuizQuestion question,
            String answer,
            boolean correct,
            String explanation
    ) {

        QuizAttempt attempt = new QuizAttempt();

        attempt.setQuestion(question);
        attempt.setUserAnswer(answer);
        attempt.setCorrect(correct);
        attempt.setExplanation(explanation);
        attempt.setAnsweredAt(LocalDateTime.now());

        attemptRepository.save(attempt);

        return new QuizAnswerResponse(
                correct,
                question.getCorrectAnswer(),
                explanation
        );
    }

    @Observed(
            name = "studyflow.quiz.result",
            contextualName = "quiz-result"
    )
    public QuizResultResponse getResult(
            Long sessionId
    ) {

        QuizSession session =
                sessionRepository.findById(sessionId)
                        .orElseThrow(() -> new NotFoundException("Quiz session not found"));

        ownershipService.validateOwner(session.getSubject().getId());

        List<QuizAttempt> attempts =
                attemptRepository.findAllByQuestionSessionId(sessionId);

        int total =
                session.getTotalQuestions() != null
                        ? session.getTotalQuestions()
                        : questionRepository.findAllBySessionId(sessionId).size();

        int correct =
                (int) attempts.stream()
                        .filter(QuizAttempt::getCorrect)
                        .count();

        double percentage = total == 0 ? 0.0 : correct * 100.0 / total;

        return new QuizResultResponse(total, correct, percentage);
    }
}