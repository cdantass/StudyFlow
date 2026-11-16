package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuestionReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionReviewRepository extends JpaRepository<QuestionReview, Long> {

    Optional<QuestionReview> findByUserIdAndQuestionId(Long userId, Long questionId);

    List<QuestionReview> findByUserIdAndQuestionIdIn(Long userId, Collection<Long> questionIds);
}