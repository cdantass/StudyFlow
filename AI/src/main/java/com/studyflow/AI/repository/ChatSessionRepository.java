package com.studyflow.AI.repository;

import com.studyflow.AI.entity.ChatSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatSessionRepository
        extends JpaRepository<ChatSession, Long> {

    List<ChatSession> findAllBySubjectId(
            Long subjectId
    );
}