package com.studyflow.AI.ia;

import java.util.ArrayList;
import java.util.List;

public final class ContextLimiter {

    private ContextLimiter() {
    }

    /**
     * Junta os trechos respeitando o limite de caracteres. Se não couber tudo,
     * escolhe trechos espaçados para cobrir o material inteiro, e não só o começo.
     */
    public static String join(List<String> parts, int maxChars) {

        List<String> valid = parts.stream()
                .filter(p -> p != null && !p.isBlank())
                .toList();

        long total = valid.stream().mapToLong(String::length).sum();

        List<String> selected = valid;

        if (total > maxChars) {
            int step = (int) Math.ceil((double) total / maxChars);
            selected = new ArrayList<>();
            for (int i = 0; i < valid.size(); i += step) {
                selected.add(valid.get(i));
            }
        }

        StringBuilder builder = new StringBuilder();

        for (String part : selected) {
            int extra = part.length() + (builder.isEmpty() ? 0 : 2);
            if (builder.length() + extra > maxChars) {
                break;
            }
            if (!builder.isEmpty()) {
                builder.append("\n\n");
            }
            builder.append(part);
        }

        return builder.toString();
    }

    public static String truncate(String text, int maxChars) {
        if (text == null || text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars);
    }
}