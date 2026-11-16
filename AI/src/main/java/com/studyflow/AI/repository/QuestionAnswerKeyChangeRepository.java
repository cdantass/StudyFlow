package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuestionAnswerKeyChange;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionAnswerKeyChangeRepository extends JpaRepository<QuestionAnswerKeyChange, Long> {

    List<QuestionAnswerKeyChange> findByQuestionIdOrderByChangedAtDesc(Long questionId);
}