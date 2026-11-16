package com.studyflow.AI.dto.enem;

import com.studyflow.AI.entity.EnemQuestionAttempt;

import java.time.LocalDateTime;

public record QuestionAttemptResponse(

        Long attemptId,

        Long questionId,

        String statement,

        String topic,

        String area,

        String userAnswer,

        String correctAnswer,

        Boolean correct,

        String explanation,

        LocalDateTime answeredAt

) {

    public QuestionAttemptResponse(
            EnemQuestionAttempt attempt
    ) {

        this(
                attempt.getId(),
                attempt.getQuestion().getId(),
                attempt.getQuestion().getStatement(),
                attempt.getQuestion().getTopic(),
                attempt.getQuestion()
                        .getArea()
                        .name(),
                attempt.getUserAnswer(),
                attempt.getQuestion()
                        .getCorrectAnswer(),
                attempt.getCorrect(),
                attempt.getExplanation(),
                attempt.getAnsweredAt()
        );
    }
}