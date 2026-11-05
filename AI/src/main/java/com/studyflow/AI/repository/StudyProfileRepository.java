package com.studyflow.AI.repository;

import com.studyflow.AI.entity.StudyProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StudyProfileRepository
        extends JpaRepository<StudyProfile, Long> {

    Optional<StudyProfile>
    findByUserId(Long userId);
}

