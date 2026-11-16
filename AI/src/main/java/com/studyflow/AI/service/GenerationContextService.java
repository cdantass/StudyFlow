package com.studyflow.AI.service;

import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.ia.ContextLimiter;
import com.studyflow.AI.repository.MaterialChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Decide de onde vem o conteúdo para gerar questões/flashcards:
 * - com tema: trechos do material mais próximos do tema (busca semântica);
 * - sem tema: trechos espaçados do material inteiro;
 * - sem material: vazio (o chamador usa o conhecimento do modelo, se houver tema).
 */
@Service
@RequiredArgsConstructor
public class GenerationContextService {

    private final MaterialChunkRepository chunkRepository;
    private final SemanticSearchService semanticSearchService;

    public Optional<String> resolve(Long subjectId, String topic, int maxChars) {

        List<MaterialChunk> chunks = topic == null
                ? chunkRepository.findAllBySubjectId(subjectId)
                : semanticSearchService.searchBySubject(subjectId, topic);

        String context = ContextLimiter.join(
                chunks.stream().map(MaterialChunk::getContent).toList(),
                maxChars
        );

        return context.isBlank() ? Optional.empty() : Optional.of(context);
    }

    /** Aparar e transformar vazio em null. */
    public static String cleanTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return null;
        }
        return topic.trim().replaceAll("\\s+", " ");
    }
}