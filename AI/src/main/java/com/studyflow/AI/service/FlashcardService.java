package com.studyflow.AI.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyflow.AI.dto.flashcard.FlashcardResponse;
import com.studyflow.AI.dto.flashcard.GenerateFlashcardsRequest;
import com.studyflow.AI.entity.Flashcard;
import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.ia.OllamaService;
import com.studyflow.AI.repository.FlashcardRepository;
import com.studyflow.AI.repository.MaterialChunkRepository;
import com.studyflow.AI.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FlashcardService {

    private final FlashcardRepository repository;

    private final SubjectRepository subjectRepository;

    private final MaterialChunkRepository chunkRepository;

    private final OllamaService ollamaService;

    public List<FlashcardResponse> generate(
            Long subjectId,
            GenerateFlashcardsRequest request
    ) {

        Subject subject =
                subjectRepository.findById(subjectId)
                        .orElseThrow(
                                () -> new NotFoundException(
                                        "Subject not found"
                                )
                        );

        String context =
                chunkRepository
                        .findAllBySubjectId(subjectId)
                        .stream()
                        .map(MaterialChunk::getContent)
                        .collect(Collectors.joining("\n\n"));

        String prompt = """
                Com base exclusivamente no conteúdo abaixo,
                gere %d flashcards.

                Retorne APENAS JSON válido.

                Exemplo:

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
                        request.quantity(),
                        context
                );

        String response =
                ollamaService.generate(prompt);

        ObjectMapper mapper =
                new ObjectMapper();

        try {

            List<Map<String, String>> generated =
                    mapper.readValue(
                            response,
                            new TypeReference<>() {
                            }
                    );

            List<Flashcard> flashcards =
                    generated.stream()
                            .map(card -> {

                                Flashcard flashcard =
                                        new Flashcard();

                                flashcard.setSubject(subject);

                                flashcard.setQuestion(
                                        card.get("question")
                                );

                                flashcard.setAnswer(
                                        card.get("answer")
                                );

                                return repository.save(
                                        flashcard
                                );
                            })
                            .toList();

            return flashcards.stream()
                    .map(FlashcardResponse::new)
                    .toList();

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Error generating flashcards",
                    exception
            );
        }
    }

    public List<FlashcardResponse> findAll(
            Long subjectId
    ) {

        return repository
                .findAllBySubjectId(
                        subjectId
                )
                .stream()
                .map(FlashcardResponse::new)
                .toList();
    }
}