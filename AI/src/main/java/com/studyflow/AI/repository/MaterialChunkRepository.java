package com.studyflow.AI.repository;

import com.studyflow.AI.entity.MaterialChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MaterialChunkRepository
        extends JpaRepository<MaterialChunk, Long> {

    @Query("""
            SELECT chunk
            FROM MaterialChunk chunk
            WHERE chunk.material.subject.id = :subjectId
            ORDER BY chunk.material.id, chunk.chunkIndex
            """)
    List<MaterialChunk> findAllBySubjectId(@Param("subjectId") Long subjectId);

    List<MaterialChunk> findAllByMaterialIdOrderByChunkIndex(Long materialId);
}