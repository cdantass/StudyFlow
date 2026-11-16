package com.studyflow.AI.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PerformanceMathTest {

    @Test
    @DisplayName("Percentual com 1 casa decimal")
    void percent() {
        assertThat(PerformanceMath.percent(8, 10)).isEqualTo(80.0);
        assertThat(PerformanceMath.percent(1, 3)).isEqualTo(33.3);
        assertThat(PerformanceMath.percent(2, 3)).isEqualTo(66.7);
        assertThat(PerformanceMath.percent(5, 5)).isEqualTo(100.0);
    }

    @Test
    @DisplayName("Sem respostas o percentual é null, não 0")
    void percentWithoutAnswers() {
        assertThat(PerformanceMath.percent(0, 0)).isNull();
    }

    @Test
    @DisplayName("Indicador só é confiável com pelo menos 10 respostas")
    void reliable() {
        assertThat(PerformanceMath.reliable(9)).isFalse();
        assertThat(PerformanceMath.reliable(10)).isTrue();
    }
}