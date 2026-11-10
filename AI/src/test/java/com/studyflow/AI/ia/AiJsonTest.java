
package com.studyflow.AI.ia;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.infra.exception.AiResponseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiJsonTest {

    private static final TypeReference<Map<String, Object>> OBJECT =
            new TypeReference<>() {};

    private static final TypeReference<List<Map<String, Object>>> ARRAY =
            new TypeReference<>() {};

    @Test
    @DisplayName("AiJson: extrai JSON de bloco markdown json")
    void extractsJsonFence() {
        Map<String, Object> result = AiJson.parse(
                "```json\n{\"name\":\"Ana\"}\n```",
                OBJECT
        );

        assertThat(result).containsEntry("name", "Ana");
    }

    @Test
    @DisplayName("AiJson: ignora texto antes e depois do JSON")
    void extractsJsonSurroundedByText() {
        Map<String, Object> result = AiJson.parse(
                "Resultado: {\"ok\":true} fim da resposta",
                OBJECT
        );

        assertThat(result).containsEntry("ok", true);
    }

    @Test
    @DisplayName("AiJson: não confunde chaves e colchetes dentro de strings")
    void ignoresBracketsInsideStrings() {
        Map<String, Object> result = AiJson.parse(
                "{\"text\":\"chaves { } e colchetes [ ]\"}",
                OBJECT
        );

        assertThat(result.get("text"))
                .isEqualTo("chaves { } e colchetes [ ]");
    }

    @Test
    @DisplayName("AiJson: trata aspas escapadas dentro de strings")
    void handlesEscapedQuotes() {
        Map<String, Object> result = AiJson.parse(
                "{\"text\":\"ele disse \\\"oi\\\"\"}",
                OBJECT
        );

        assertThat(result.get("text")).isEqualTo("ele disse \"oi\"");
    }

    @Test
    @DisplayName("AiJson: aceita arrays e objetos aninhados")
    void parsesNestedArrays() {
        List<Map<String, Object>> result = AiJson.parse(
                "[{\"items\":[{\"n\":1},{\"n\":2}]}]",
                ARRAY
        );

        assertThat((List<?>) result.getFirst().get("items"))
                .hasSize(2);
    }

    @Test
    @DisplayName("AiJson: rejeita resposta sem JSON")
    void rejectsNoJson() {
        assertThatThrownBy(() ->
                AiJson.parse("Não consegui gerar", OBJECT)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A resposta da IA não contém JSON");
    }

    @Test
    @DisplayName("AiJson: rejeita resposta vazia")
    void rejectsBlank() {
        assertThatThrownBy(() ->
                AiJson.parse("   ", OBJECT)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA retornou uma resposta vazia");
    }

    @Test
    @DisplayName("AiJson: rejeita resposta nula")
    void rejectsNull() {
        assertThatThrownBy(() ->
                AiJson.parse(null, OBJECT)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA retornou uma resposta vazia");
    }

    @Test
    @DisplayName("AiJson: rejeita JSON incompleto")
    void rejectsIncompleteJson() {
        assertThatThrownBy(() ->
                AiJson.parse("{\"name\":\"Ana\"", OBJECT)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("O JSON retornado pela IA está incompleto");
    }

    @Test
    @DisplayName("AiJson: rejeita JSON balanceado mas inválido")
    void rejectsInvalidJson() {
        assertThatThrownBy(() ->
                AiJson.parse("{name:Ana}", OBJECT)
        )
                .isInstanceOf(AiResponseException.class)
                .hasMessage("A IA retornou um JSON inválido");
    }
}
