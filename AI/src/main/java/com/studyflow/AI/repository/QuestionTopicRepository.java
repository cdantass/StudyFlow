package com.studyflow.AI.repository;

import com.studyflow.AI.entity.QuestionTopic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionTopicRepository extends JpaRepository<QuestionTopic, Long> {

    List<QuestionTopic> findByQuestionId(Long questionId);
}