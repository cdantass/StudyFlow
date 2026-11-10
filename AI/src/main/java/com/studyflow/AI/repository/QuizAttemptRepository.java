package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    List<QuizAttempt> findAllByQuestionSessionSubjectId(Long subjectId);

    List<QuizAttempt> findAllByQuestionSessionId(Long sessionId);

    boolean existsByQuestionId(Long questionId);
}
