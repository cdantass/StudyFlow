package com.studyflow.AI.ia;

public record OllamaRequest(
        String model,
        String prompt,
        boolean stream
) {
}