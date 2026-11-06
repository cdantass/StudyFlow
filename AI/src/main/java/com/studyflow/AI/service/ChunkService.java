package com.studyflow.AI.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ChunkService {

    private static final int CHUNK_SIZE = 1000;
    private static final int OVERLAP = 150;

    public List<String> chunk(String text) {

        if (text == null || text.isBlank()) {
            return List.of();
        }

        String normalized = text
                .replaceAll("\\r\\n?", "\n")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();

        List<String> chunks = new ArrayList<>();
        int start = 0;

        while (start < normalized.length()) {

            int end = Math.min(start + CHUNK_SIZE, normalized.length());

            if (end < normalized.length()) {
                end = findBreak(normalized, start, end);
            }

            String piece = normalized.substring(start, end).strip();

            if (!piece.isEmpty()) {
                chunks.add(piece);
            }

            if (end >= normalized.length()) {
                break;
            }

            start = Math.max(end - OVERLAP, start + 1);
        }

        return chunks;
    }

    /** Procura um bom ponto de corte (parágrafo, frase, linha, espaço) na 2ª metade do bloco. */
    private int findBreak(String text, int start, int end) {

        int min = start + CHUNK_SIZE / 2;

        for (String separator : new String[]{"\n\n", ". ", "\n", " "}) {
            int index = text.lastIndexOf(separator, end - 1);
            if (index >= min) {
                return index + separator.length();
            }
        }

        return end;
    }
}