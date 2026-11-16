package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuestionSolution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QuestionSolutionRepository extends JpaRepository<QuestionSolution, Long> {

    Optional<QuestionSolution> findByQuestionId(Long questionId);
}