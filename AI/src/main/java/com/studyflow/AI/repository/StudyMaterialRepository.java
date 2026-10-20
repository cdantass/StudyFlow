package com.studyflow.AI.repository;

import com.studyflow.AI.entity.StudyMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyMaterialRepository extends JpaRepository<StudyMaterial, Long> {

    List<StudyMaterial> findAllBySubjectId(Long subjectId);

    Optional<StudyMaterial> findByIdAndSubjectId(Long materialId, Long subjectId);
}
