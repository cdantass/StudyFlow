package com.studyflow.AI.dto.quiz;

import java.util.List;

public record QuizSessionResponse(
        Long sessionId,
        Integer totalQuestions,
        String difficulty,
        List<QuizQuestionResponse> questions
) {
}
