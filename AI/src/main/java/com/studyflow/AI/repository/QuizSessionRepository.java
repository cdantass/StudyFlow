package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuizSession;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizSessionRepository
        extends JpaRepository<QuizSession, Long> {
}
