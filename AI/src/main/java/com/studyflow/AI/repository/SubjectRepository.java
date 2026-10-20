package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubjectRepository extends JpaRepository<Subject, Long> {

    List<Subject> findAllByUserId(Long userId);

    Optional<Subject> findByIdAndUserId(Long subjectId, Long userId);
}