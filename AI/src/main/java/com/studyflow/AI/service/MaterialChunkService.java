package com.studyflow.AI.service;

import com.studyflow.AI.entity.MaterialChunk;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.repository.MaterialChunkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaterialChunkService {

    private final MaterialChunkRepository repository;

    private final ChunkService chunkService;

    private final EmbeddingService embeddingService;

    public void createChunks(StudyMaterial material) {

        List<String> contents = chunkService.chunk(material.getExtractedText());

        List<MaterialChunk> chunks = new ArrayList<>(contents.size());

        for (int index = 0; index < contents.size(); index++) {

            String content = contents.get(index);

            MaterialChunk chunk = new MaterialChunk();
            chunk.setMaterial(material);
            chunk.setChunkIndex(index);
            chunk.setContent(content);
            chunk.setEmbedding(
                    embeddingService.generateEmbedding(content).toString()
            );

            chunks.add(chunk);
        }

        repository.saveAll(chunks);
    }
}