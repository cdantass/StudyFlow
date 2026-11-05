package com.studyflow.AI.repository;

import com.studyflow.AI.entity.MaterialChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MaterialChunkRepository
        extends JpaRepository<MaterialChunk, Long> {

    @Query("""

            SELECT chunk
       FROM MaterialChunk chunk
       WHERE chunk.material.subject.id = :subjectId
       """)
    List<MaterialChunk> findAllBySubjectId(
            Long subjectId
    );
    }