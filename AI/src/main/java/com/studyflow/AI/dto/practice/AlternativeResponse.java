package com.studyflow.AI.dto.practice;

/** Alternativa vista pelo aluno durante a tentativa: nunca carrega explicação nem gabarito. */
public record AlternativeResponse(

        String label,

        String text

) {
}