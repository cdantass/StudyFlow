package com.studyflow.AI.dto.quiz;

public record FollowUpQuestionResponse(
        String topic,
        String question,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String optionE,
        String correctAnswer
) {
}