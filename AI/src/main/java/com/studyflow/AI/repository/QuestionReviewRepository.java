package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuestionReview;
import com.studyflow.AI.entity.enums.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionReviewRepository extends JpaRepository<QuestionReview, Long> {

    Optional<QuestionReview> findByUserIdAndQuestionId(Long userId, Long questionId);

    List<QuestionReview> findByUserIdAndQuestionIdIn(Long userId, Collection<Long> questionIds);

    @EntityGraph(attributePaths = "question")
    Page<QuestionReview> findByUserIdAndStatusOrderByLastWrongAtDesc(
            Long userId,
            ReviewStatus status,
            Pageable pageable
    );
}