package com.studyflow.AI.service;

import com.studyflow.AI.infra.exception.AiResponseException;
import io.micrometer.observation.annotation.Observed;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class EmbeddingService {

    private final RestClient client;
    private final String embeddingModel;

    public EmbeddingService(
            @Qualifier("ollamaRestClient") RestClient client,
            @Value("${ollama.embedding-model:nomic-embed-text}") String embeddingModel
    ) {
        this.client = client;
        this.embeddingModel = embeddingModel;
    }

    @SuppressWarnings("unchecked")
    @Observed(
            name = "studyflow.ollama.embedding",
            contextualName = "ollama-embedding"
    )
    public List<Double> generateEmbedding(
            String text
    ) {

        Map<String, Object> request = Map.of(
                "model", embeddingModel,
                "prompt", text
        );

        Map<String, Object> response = client.post()
                .uri("/api/embeddings")
                .body(request)
                .retrieve()
                .body(Map.class);

        Object embedding = response == null ? null : response.get("embedding");

        if (!(embedding instanceof List<?> list) || list.isEmpty()) {
            throw new AiResponseException("O Ollama não retornou o embedding");
        }

        return (List<Double>) list;
    }

    public List<Double> fromString(String embedding) {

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

    public double cosineSimilarity(List<Double> a, List<Double> b) {

        if (a.size() != b.size()) {
            return 0;
        }

        double dotProduct = 0;
        double normA = 0;
        double normB = 0;

        for (int i = 0; i < a.size(); i++) {
            double x = a.get(i);
            double y = b.get(i);

            dotProduct += x * y;
            normA += x * x;
            normB += y * y;
        }

        if (normA == 0 || normB == 0) {
            return 0;
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}