package com.studyflow.AI.repository;

import com.studyflow.AI.entity.MaterialChunk;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialChunkRepository
        extends JpaRepository<MaterialChunk, Long> {

    List<MaterialChunk> findAllByMaterialIdOrderByChunkIndex(
            Long materialId
    );
}