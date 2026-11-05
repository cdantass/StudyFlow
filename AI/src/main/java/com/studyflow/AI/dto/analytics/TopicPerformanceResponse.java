package com.studyflow.AI.dto.analytics;

public record TopicPerformanceResponse(

        String topic,

        Integer totalQuestions,

        Integer correctAnswers,

        Double accuracy

) {
}
