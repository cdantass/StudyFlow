package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.studyflow.AI.dto.flashcard.FlashcardResponse;
import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.entity.Flashcard;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.ia.AiJson;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.repository.FlashcardRepository;
import com.studyflow.AI.repository.MaterialChunkRepository;
import com.studyflow.AI.service.SubjectOwnershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class FlashcardService {

    private static final int MAX_CONTEXT_CHARS = 12_000;
    private static final int DEFAULT_QUANTITY = 10;
    private static final int MAX_QUANTITY = 30;

    private final FlashcardRepository repository;

    private final MaterialChunkRepository chunkRepository;

    private final OllamaService ollamaService;

    private final SubjectOwnershipService ownershipService;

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

        List<String> chunks =
                chunkRepository
                        .findAllBySubjectId(
                                subject.getId()
                        )
                        .stream()
                        .map(
                                MaterialChunk::getContent
                        )
                        .toList();

        if (chunks.isEmpty()) {

            throw new IllegalArgumentException(
                    "Subject has no materials to generate flashcards from"
            );
        }

        String prompt = """
                Com base exclusivamente no conteúdo abaixo,
                gere %d flashcards em português.

                Retorne APENAS JSON válido.

                [
                  {
                    "question":"...",
                    "answer":"..."
                  }
                ]

                CONTEÚDO:

                %s
                """
                .formatted(
                        quantity,
                        ContextLimiter.join(
                                chunks,
                                MAX_CONTEXT_CHARS
                        )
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