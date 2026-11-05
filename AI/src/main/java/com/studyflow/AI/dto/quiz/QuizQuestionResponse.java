package com.studyflow.AI.dto.quiz;

public record QuizQuestionResponse(

        Long id,

        String question,

        String optionA,

        String optionB,

        String optionC,

        String optionD

) {
}