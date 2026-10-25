package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Summary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SummaryRepository extends JpaRepository<Summary, Long> {

    List<Summary> findAllByStudyMaterialId(Long studyMaterialId);
}
