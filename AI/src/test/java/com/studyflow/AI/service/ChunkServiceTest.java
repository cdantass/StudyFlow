
package com.studyflow.AI.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkServiceTest {

    private final ChunkService service = new ChunkService();

    @Test
    @DisplayName("ChunkService: retorna lista vazia para texto nulo ou vazio")
    void emptyInput() {
        assertThat(service.chunk(null)).isEmpty();
        assertThat(service.chunk("  \n ")).isEmpty();
    }

    @Test
    @DisplayName("ChunkService: mantém texto curto em um único chunk")
    void shortText() {
        assertThat(service.chunk("Texto curto para estudo."))
                .containsExactly("Texto curto para estudo.");
    }

    @Test
    @DisplayName("ChunkService: cria chunks com sobreposição de 150 caracteres")
    void overlap() {
        String text = "a".repeat(2200);

        List<String> chunks = service.chunk(text);

        assertThat(chunks).hasSize(3);
        assertThat(chunks.get(0)).hasSize(1000);
        assertThat(chunks.get(1)).hasSize(1000);
        assertThat(chunks.get(2)).hasSize(500);

        assertThat(chunks.get(0).substring(850))
                .isEqualTo(chunks.get(1).substring(0, 150));
    }

    @Test
    @DisplayName("ChunkService: prefere quebrar em parágrafo quando possível")
    void paragraphBreak() {
        String text = "a".repeat(700)
                + "\n\n"
                + "b".repeat(700);

        List<String> chunks = service.chunk(text);

        assertThat(chunks).hasSize(2);
        assertThat(chunks.getFirst()).endsWith("a");
        assertThat(chunks.get(1)).contains("b".repeat(700));
    }

    @Test
    @DisplayName("ChunkService: divide texto sem separadores")
    void noSeparators() {
        List<String> chunks = service.chunk("x".repeat(1200));

        assertThat(chunks).hasSize(2);
        assertThat(chunks.getFirst()).hasSize(1000);
        assertThat(chunks.get(1)).hasSize(350);
    }

    @Test
    @DisplayName("ChunkService: normaliza CRLF, espaços e quebras excessivas")
    void normalizesWhitespace() {
        assertThat(service.chunk(
                "  primeiro   trecho\r\n\r\n\r\n segundo\t trecho  "
        )).containsExactly("primeiro trecho\n\n segundo trecho");
    }
}
