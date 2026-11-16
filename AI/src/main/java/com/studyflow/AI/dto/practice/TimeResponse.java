package com.studyflow.AI.dto.practice;

public record TimeResponse(

        long effectiveSeconds,

        long pausedSeconds,

        long avgPerQuestionSeconds

) {
}