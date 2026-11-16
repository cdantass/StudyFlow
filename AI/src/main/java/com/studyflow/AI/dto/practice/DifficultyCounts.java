package com.studyflow.AI.dto.practice;

/** Quantidade de questões por dificuldade. */
public record DifficultyCounts(int easy, int medium, int hard, int total) {

    public static DifficultyCounts of(int easy, int medium, int hard) {
        return new DifficultyCounts(easy, medium, hard, easy + medium + hard);
    }

    public static DifficultyCounts empty() {
        return new DifficultyCounts(0, 0, 0, 0);
    }
}