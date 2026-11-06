package com.studyflow.AI.ia;

import com.studyflow.AI.infra.exception.AiResponseException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
public class OllamaService {

    private final RestClient client;
    private final String model;
    private final int numCtx;

    public OllamaService(
            @Qualifier("ollamaRestClient") RestClient client,
            @Value("${ollama.model}") String model,
            @Value("${ollama.num-ctx:8192}") int numCtx
    ) {
        this.client = client;
        this.model = model;
        this.numCtx = numCtx;
    }

    public String generate(String prompt) {

        Map<String, Object> request = Map.of(
                "model", model,
                "prompt", prompt,
                "stream", false,
                "options", Map.of("num_ctx", numCtx)
        );

        Map<?, ?> response = client.post()
                .uri("/api/generate")
                .body(request)
                .retrieve()
                .body(Map.class);

        Object text = response == null ? null : response.get("response");

        if (text == null) {
            throw new AiResponseException("O Ollama retornou uma resposta vazia");
        }

        return text.toString();
    }

    public String generateSummary(String text) {

        String prompt = """
                Faça um resumo objetivo do texto abaixo:

                %s
                """.formatted(text);

        return generate(prompt);
    }
}