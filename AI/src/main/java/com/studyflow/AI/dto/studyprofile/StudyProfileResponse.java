package com.studyflow.AI.dto.studyprofile;

public record StudyProfileResponse(

        Long userId,

        Integer totalQuestions,

        Integer totalCorrectAnswers,

        Double overallAccuracy,

        String strongestTopic,

        String weakestTopic

) {
}
