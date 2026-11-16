package com.studyflow.AI.repository;

import com.studyflow.AI.entity.GeneratedQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GeneratedQuestionRepository extends JpaRepository<GeneratedQuestion, Long> {

    Optional<GeneratedQuestion> findByQuestionId(Long questionId);
}