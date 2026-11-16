package com.studyflow.AI.dto.practice;

/** Desempenho por disciplina ou assunto. */
public record GroupStatResponse(

        Long id,

        String name,

        int correct,

        int total,

        Double percent,

        boolean reliable

) {
}