package com.studyflow.AI.dto.quiz;

public record QuizAnswerResponse(

        Boolean correct,

        String correctAnswer,

        String explanation

) {
}