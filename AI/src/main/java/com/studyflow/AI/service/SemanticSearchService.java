package com.studyflow.AI.service;


import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.repository.MaterialChunkRepository;
import com.studyflow.AI.service.EmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SemanticSearchService {

    private final MaterialChunkRepository repository;

    private final EmbeddingService embeddingService;

    public List<MaterialChunk> search(
            Long materialId,
            String question
    ) {

        List<Double> questionEmbedding =
                embeddingService
                        .generateEmbedding(
                                question
                        );

        return repository
                .findAllByMaterialIdOrderByChunkIndex(
                        materialId
                )
                .stream()
                .sorted(
                        Comparator.comparingDouble(
                                chunk ->
                                        -embeddingService
                                                .cosineSimilarity(
                                                        questionEmbedding,
                                                        embeddingService
                                                                .fromString(
                                                                        chunk.getEmbedding()
                                                                )
                                                )
                        )
                )
                .limit(5)
                .toList();
    }
}