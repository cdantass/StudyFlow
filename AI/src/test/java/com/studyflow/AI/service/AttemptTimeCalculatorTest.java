package com.studyflow.AI.service;

import com.studyflow.AI.entity.enums.AttemptStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AttemptTimeCalculatorTest {

    private static final Instant START = Instant.parse("2026-01-01T10:00:00Z");

    @Test
    @DisplayName("Sem pausas: tempo é agora - início")
    void withoutPauses() {
        long elapsed = AttemptTimeCalculator.elapsedSeconds(
                AttemptStatus.IN_PROGRESS, START, null, null, 0, START.plusSeconds(600));

        assertThat(elapsed).isEqualTo(600);
    }

    @Test
    @DisplayName("Com pausa já retomada: desconta o total pausado")
    void withResumedPause() {
        long elapsed = AttemptTimeCalculator.elapsedSeconds(
                AttemptStatus.IN_PROGRESS, START, null, null, 300, START.plusSeconds(600));

        assertThat(elapsed).isEqualTo(300);
    }

    @Test
    @DisplayName("Pausada: o tempo congela e não cresce com o relógio")
    void pausedFreezes() {
        long elapsed = AttemptTimeCalculator.elapsedSeconds(
                AttemptStatus.PAUSED, START, START.plusSeconds(400), null, 100, START.plusSeconds(9999));

        assertThat(elapsed).isEqualTo(300);
    }

    @Test
    @DisplayName("Finalizada: usa finishedAt")
    void finished() {
        long elapsed = AttemptTimeCalculator.elapsedSeconds(
                AttemptStatus.FINISHED, START, null, START.plusSeconds(500), 120, START.plusSeconds(9999));

        assertThat(elapsed).isEqualTo(380);
    }

    @Test
    @DisplayName("Nunca retorna tempo negativo")
    void neverNegative() {
        long elapsed = AttemptTimeCalculator.elapsedSeconds(
                AttemptStatus.IN_PROGRESS, START, null, null, 5000, START.plusSeconds(10));

        assertThat(elapsed).isZero();
    }
}