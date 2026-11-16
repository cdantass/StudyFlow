package com.studyflow.AI.dto.quiz;

import com.studyflow.AI.entity.QuizQuestion;

public record QuizQuestionResponse(
        Long id,
        String question,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String optionE
) {

    public static QuizQuestionResponse from(QuizQuestion q) {
        return new QuizQuestionResponse(
                q.getId(),
                q.getQuestion(),
                q.getOptionA(),
                q.getOptionB(),
                q.getOptionC(),
                q.getOptionD(),
                q.getOptionE()
        );
    }
}