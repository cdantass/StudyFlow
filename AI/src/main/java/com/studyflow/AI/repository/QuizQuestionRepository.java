package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuizQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizQuestionRepository
        extends JpaRepository<QuizQuestion, Long> {

    List<QuizQuestion> findAllBySessionId(
            Long sessionId
    );
}
