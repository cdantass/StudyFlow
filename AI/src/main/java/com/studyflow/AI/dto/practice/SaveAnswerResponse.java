package com.studyflow.AI.dto.practice;

/** Confirma o salvamento sem revelar se a resposta está certa. */
public record SaveAnswerResponse(

        int position,

        String selectedLabel,

        int answeredCount,

        int total

) {
}