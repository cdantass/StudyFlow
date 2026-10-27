package com.studyflow.AI.ia;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class OllamaService {

    @Value("${ollama.url}")
    private String ollamaUrl;

    public String generate(String prompt) {

        RestClient restClient = RestClient.create();

        Map<String, Object> request = Map.of(
                "model", "llama3.2",
                "prompt", prompt,
                "stream", false
        );

        Map response =
                restClient.post()
                        .uri(ollamaUrl + "/api/generate")
                        .body(request)
                        .retrieve()
                        .body(Map.class);

        return response.get("response")
                .toString();
    }

    public String generateSummary(String text) {

        String prompt = """
                Faça um resumo objetivo do texto abaixo:

                %s
                """.formatted(text);

        return generate(prompt);
    }
}