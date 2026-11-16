package com.studyflow.AI.service;

import com.studyflow.AI.entity.EnemQuestion;
import com.studyflow.AI.entity.EnemQuestionAttempt;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.repository.EnemQuestionAttemptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class EnemQuestionAttemptPersistenceService {

    private final EnemQuestionAttemptRepository repository;

    @Transactional
    public EnemQuestionAttempt save(
            User user,
            EnemQuestion question,
            String userAnswer,
            boolean correct,
            String explanation
    ) {

        EnemQuestionAttempt attempt =
                new EnemQuestionAttempt();

        attempt.setUser(user);
        attempt.setQuestion(question);
        attempt.setUserAnswer(userAnswer);
        attempt.setCorrect(correct);
        attempt.setExplanation(explanation);
        attempt.setAnsweredAt(
                LocalDateTime.now()
        );

        return repository.save(
                attempt
        );
    }
}