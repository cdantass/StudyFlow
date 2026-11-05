package com.studyflow.AI.dto.quiz;

public record QuizResultResponse(

        Integer total,

        Integer correct,

        Double percentage

) {
}
