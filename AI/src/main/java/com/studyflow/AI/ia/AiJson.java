package com.studyflow.AI.ia;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyflow.AI.infra.exception.AiResponseException;

public final class AiJson {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private AiJson() {
    }

    public static <T> T parse(String raw, TypeReference<T> type) {
        String json = extract(raw);

        try {
            return MAPPER.readValue(json, type);
        } catch (JsonProcessingException exception) {
            throw new AiResponseException(
                    "A IA retornou um JSON inválido", exception
            );
        }
    }

    /** Devolve o primeiro objeto/array JSON balanceado encontrado no texto. */
    static String extract(String raw) {

        if (raw == null || raw.isBlank()) {
            throw new AiResponseException("A IA retornou uma resposta vazia");
        }

        String text = raw.strip();

        int start = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[' || c == '{') {
                start = i;
                break;
            }
        }

        if (start < 0) {
            throw new AiResponseException("A resposta da IA não contém JSON");
        }

        char open = text.charAt(start);
        char close = open == '[' ? ']' : '}';

        int depth = 0;
        boolean inString = false;
        boolean escaped = false;

        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);

            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }

            if (c == '"') {
                inString = true;
            } else if (c == open) {
                depth++;
            } else if (c == close) {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }

        throw new AiResponseException("O JSON retornado pela IA está incompleto");
    }
}