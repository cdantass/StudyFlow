
package com.studyflow.AI.ia;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ContextLimiterTest {

    @Test
    @DisplayName("ContextLimiter: junta trechos com duas quebras de linha")
    void joinsParts() {
        assertThat(ContextLimiter.join(
                List.of("Parte 1", "Parte 2"),
                30
        )).isEqualTo("Parte 1\n\nParte 2");
    }

    @Test
    @DisplayName("ContextLimiter: ignora trechos nulos e em branco")
    void ignoresNullAndBlankParts() {
        assertThat(ContextLimiter.join(
                Arrays.asList(null, " ", "Conteúdo"),
                20
        )).isEqualTo("Conteúdo");
    }

    @Test
    @DisplayName("ContextLimiter: não ultrapassa limite de caracteres")
    void respectsMaxChars() {
        String result = ContextLimiter.join(
                List.of("12345", "67890", "abcde"),
                8
        );

        assertThat(result.length()).isLessThanOrEqualTo(8);
    }

    @Test
    @DisplayName("ContextLimiter: retorna vazio sem conteúdo útil")
    void returnsEmptyWhenNoValidParts() {
        assertThat(ContextLimiter.join(
                List.of("", "  "),
                100
        )).isEmpty();
    }

    @Test
    @DisplayName("ContextLimiter: trunca texto exatamente no limite")
    void truncatesAtLimit() {
        assertThat(ContextLimiter.truncate("abcdefgh", 5))
                .isEqualTo("abcde");
    }

    @Test
    @DisplayName("ContextLimiter: mantém texto nulo e texto dentro do limite")
    void truncateKeepsNullAndShortText() {
        assertThat(ContextLimiter.truncate(null, 5)).isNull();
        assertThat(ContextLimiter.truncate("abc", 5)).isEqualTo("abc");
    }
}
