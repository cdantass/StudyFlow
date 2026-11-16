package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.dto.flashcard.FlashcardResponse;
import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.entity.Flashcard;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.ia.AiJson;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.repository.FlashcardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import io.micrometer.observation.annotation.Observed;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class FlashcardService {

    private static final int MAX_CONTEXT_CHARS = 12_000;
    private static final int DEFAULT_QUANTITY = 10;
    private static final int MAX_QUANTITY = 30;

    private final FlashcardRepository repository;

    private final GenerationContextService contextService;

    private final OllamaService ollamaService;

    private final SubjectOwnershipService ownershipService;

    @Observed(
            name = "studyflow.flashcard.generate",
            contextualName = "flashcard-generation"
    )
    public List<FlashcardResponse> generate(
            Long subjectId,
            GenerateFlashcardsRequest request
    ) {

        Subject subject =
                ownershipService.validateOwner(
                        subjectId
                );

        int quantity =
                request.quantity() == null
                        ? DEFAULT_QUANTITY
                        : Math.max(
                        1,
                        Math.min(
                                request.quantity(),
                                MAX_QUANTITY
                        )
                );

        String topic = GenerationContextService.cleanTopic(request.topic());

        Optional<String> context =
                contextService.resolve(subject.getId(), topic, MAX_CONTEXT_CHARS);

        if (context.isEmpty() && topic == null) {

            throw new IllegalArgumentException(
                    "Subject has no materials; inform a topic to generate flashcards"
            );
        }

        String source;
        if (context.isPresent() && topic == null) {
            source = "Com base exclusivamente no conteúdo abaixo,";
        } else if (context.isPresent()) {
            source = "Sobre o tema \"" + topic + "\", usando o conteúdo abaixo como base principal,";
        } else {
            source = "Usando seu conhecimento sobre o tema \"" + topic + "\", com precisão factual,";
        }

        String prompt = """
                %s
                gere %d flashcards em português.

                Retorne APENAS JSON válido.

                [
                  {
                    "question":"...",
                    "answer":"..."
                  }
                ]
                %s
                """
                .formatted(
                        source,
                        quantity,
                        context.map(c -> "\nCONTEÚDO:\n\n" + c + "\n").orElse("")
                );

        List<Map<String, String>> generated =
                AiJson.parse(
                        ollamaService.generate(
                                prompt
                        ),
                        new TypeReference<
                                List<Map<String, String>>
                                >() {
                        }
                );

        List<Flashcard> flashcards =
                generated.stream()
                        .filter(
                                Objects::nonNull
                        )
                        .filter(
                                card ->
                                        notBlank(
                                                card.get(
                                                        "question"
                                                )
                                        )
                                                &&
                                                notBlank(
                                                        card.get(
                                                                "answer"
                                                        )
                                                )
                        )
                        .limit(quantity)
                        .map(card -> {

                            Flashcard flashcard =
                                    new Flashcard();

                            flashcard.setSubject(
                                    subject
                            );

                            flashcard.setQuestion(
                                    card.get(
                                            "question"
                                    ).trim()
                            );

                            flashcard.setAnswer(
                                    card.get(
                                            "answer"
                                    ).trim()
                            );

                            return flashcard;
                        })
                        .toList();

        if (flashcards.isEmpty()) {

            throw new AiResponseException(
                    "A IA não retornou flashcards válidos"
            );
        }

        return repository
                .saveAll(
                        flashcards
                )
                .stream()
                .map(
                        FlashcardResponse::new
                )
                .toList();
    }

    public List<FlashcardResponse> findAll(
            Long subjectId
    ) {

        Subject subject =
                ownershipService.validateOwner(
                        subjectId
                );

        return repository
                .findAllBySubjectId(
                        subject.getId()
                )
                .stream()
                .map(
                        FlashcardResponse::new
                )
                .toList();
    }

    private boolean notBlank(
            String value
    ) {

        return value != null
                && !value.isBlank();
    }
}