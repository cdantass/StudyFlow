package com.studyflow.AI.service;

import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.repository.MaterialChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MaterialChunkService {

    private final MaterialChunkRepository repository;

    private final ChunkService chunkService;

    private final EmbeddingService embeddingService;

    public void createChunks(
            StudyMaterial material
    ) {

        List<String> chunks =
                chunkService.chunk(
                        material.getExtractedText()
                );

        for (
                int index = 0;
                index < chunks.size();
                index++
        ) {

            String content = chunks.get(index);

            List<Double> embedding =
                    embeddingService.generateEmbedding(
                            content
                    );

            MaterialChunk chunk =
                    new MaterialChunk();

            chunk.setMaterial(material);
            chunk.setChunkIndex(index);
            chunk.setContent(content);

            chunk.setEmbedding(
                    embedding.toString()
            );

            repository.save(chunk);
        }
    }
}