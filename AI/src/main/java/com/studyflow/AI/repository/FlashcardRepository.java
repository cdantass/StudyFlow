package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Flashcard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FlashcardRepository
        extends JpaRepository<Flashcard, Long> {

    List<Flashcard> findAllBySubjectId(
            Long subjectId
    );
}