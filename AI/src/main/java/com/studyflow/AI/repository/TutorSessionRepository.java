package com.studyflow.AI.repository;

import com.studyflow.AI.chat.TutorSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TutorSessionRepository
        extends JpaRepository<TutorSession, Long> {

    Optional<TutorSession>
    findByUserIdAndSubjectId(
            Long userId,
            Long subjectId
    );
}