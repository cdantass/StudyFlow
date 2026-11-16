package com.studyflow.AI.service;

import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.repository.MaterialChunkRepository;
import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SemanticSearchService {

    private static final int TOP_K = 5;

    private final MaterialChunkRepository repository;

    private final EmbeddingService embeddingService;

    private record Scored(MaterialChunk chunk, double score) {
    }

    @Observed(
            name = "studyflow.semantic.search",
            contextualName = "semantic-search"
    )
    public List<MaterialChunk> search(
            Long materialId,
            String question
    ) {
        return rank(
                repository.findAllByMaterialIdOrderByChunkIndex(materialId),
                question
        );
    }

    @Observed(
            name = "studyflow.semantic.search.subject",
            contextualName = "semantic-search-subject"
    )
    public List<MaterialChunk> searchBySubject(
            Long subjectId,
            String question
    ) {
        return rank(
                repository.findAllBySubjectId(subjectId),
                question
        );
    }

    private List<MaterialChunk> rank(List<MaterialChunk> chunks, String question) {

        if (chunks.isEmpty()) {
            return List.of();
        }

        List<Double> questionEmbedding =
                embeddingService.generateEmbedding(question);

        return chunks.stream()
                .filter(chunk -> chunk.getEmbedding() != null)
                .map(chunk -> new Scored(
                        chunk,
                        embeddingService.cosineSimilarity(
                                questionEmbedding,
                                embeddingService.fromString(chunk.getEmbedding())
                        )
                ))
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(TOP_K)
                .map(Scored::chunk)
                .toList();
    }
}