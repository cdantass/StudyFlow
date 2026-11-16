package com.studyflow.AI.repository;

import com.studyflow.AI.entity.ClassificationReview;
import com.studyflow.AI.entity.enums.ClassificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassificationReviewRepository extends JpaRepository<ClassificationReview, Long> {

    Page<ClassificationReview> findByStatus(ClassificationStatus status, Pageable pageable);

    List<ClassificationReview> findByQuestionIdOrderByCreatedAtDesc(Long questionId);
}