package com.studyflow.AI.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmbeddingService {

    @Value("${ollama.url}")
    private String ollamaUrl;

    public List<Double> generateEmbedding(
            String text
    ) {

        RestClient client =
                RestClient.create();

        Map<String, Object> request =
                Map.of(
                        "model",
                        "nomic-embed-text",
                        "prompt",
                        text
                );

        Map response =
                client.post()
                        .uri(
                                ollamaUrl
                                        + "/api/embeddings"
                        )
                        .body(request)
                        .retrieve()
                        .body(Map.class);

        return (List<Double>)
                response.get("embedding");
    }

    public List<Double> fromString(
            String embedding
    ) {

        return Arrays.stream(
                        embedding
                                .replace("[", "")
                                .replace("]", "")
                                .split(",")
                )
                .map(String::trim)
                .map(Double::parseDouble)
                .toList();
    }

    public double cosineSimilarity(
            List<Double> a,
            List<Double> b
    ) {

        double dotProduct = 0;
        double normA = 0;
        double normB = 0;

        for (int i = 0; i < a.size(); i++) {

            dotProduct +=
                    a.get(i) * b.get(i);

            normA +=
                    Math.pow(a.get(i), 2);

            normB +=
                    Math.pow(b.get(i), 2);
        }

        return dotProduct /
                (Math.sqrt(normA)
                        * Math.sqrt(normB));
    }
}