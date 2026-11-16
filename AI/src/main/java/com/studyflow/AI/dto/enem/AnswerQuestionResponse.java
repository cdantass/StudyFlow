package com.studyflow.AI.dto.enem;

public record AnswerQuestionResponse(

        Long attemptId,

        Long questionId,

        Boolean correct,

        String userAnswer,

        String correctAnswer,

        String explanation,

        String topic

) {
}