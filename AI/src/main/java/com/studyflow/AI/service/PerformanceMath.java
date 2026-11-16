package com.studyflow.AI.service;

public final class PerformanceMath {

    /** Amostra mínima para um indicador ser considerado mais confiável. */
    public static final int MIN_RELIABLE_SAMPLE = 10;

    private PerformanceMath() {
    }

    /** Percentual com 1 casa decimal; null quando não há respostas (a interface mostra "—"). */
    public static Double percent(int correct, int total) {

        if (total <= 0) {
            return null;
        }

        return Math.round(correct * 1000.0 / total) / 10.0;
    }

    public static boolean reliable(int total) {
        return total >= MIN_RELIABLE_SAMPLE;
    }
}