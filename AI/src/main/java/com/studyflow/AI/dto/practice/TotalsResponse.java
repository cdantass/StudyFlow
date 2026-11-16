package com.studyflow.AI.dto.practice;

public record TotalsResponse(

        int correct,

        int wrong,

        int total,

        Double percent

) {
}