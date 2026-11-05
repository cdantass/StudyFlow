package com.studyflow.AI.dto.tutor;

public record TutorRequest(

        Long userId,

        Long subjectId,

        String message

) {
}