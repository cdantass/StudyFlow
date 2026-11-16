package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuestionReport;
import com.studyflow.AI.entity.enums.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface QuestionReportRepository extends JpaRepository<QuestionReport, Long> {

    boolean existsByUserIdAndQuestionIdAndStatusIn(
            Long userId,
            Long questionId,
            Collection<ReportStatus> statuses
    );

    List<QuestionReport> findByUserIdOrderByCreatedAtDesc(Long userId);

    Page<QuestionReport> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}