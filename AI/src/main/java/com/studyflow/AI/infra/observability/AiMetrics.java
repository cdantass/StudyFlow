package com.studyflow.AI.infra.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

@Component
public class AiMetrics {

    private final Counter ollamaRequests;
    private final Counter ollamaFailures;

    public AiMetrics(
            MeterRegistry registry
    ) {
        this.ollamaRequests =
                Counter.builder(
                                "studyflow.ollama.requests"
                        )
                        .description(
                                "Chamadas realizadas ao Ollama"
                        )
                        .register(registry);

        this.ollamaFailures =
                Counter.builder(
                                "studyflow.ollama.failures"
                        )
                        .description(
                                "Falhas nas chamadas ao Ollama"
                        )
                        .register(registry);
    }

    public void recordRequest() {
        ollamaRequests.increment();
    }

    public void recordFailure() {
        ollamaFailures.increment();
    }
}