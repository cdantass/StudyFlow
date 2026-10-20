package com.studyflow.AI.service;

import com.studyflow.AI.dto.StudyMaterials.MaterialResponse;
import com.studyflow.AI.dto.StudyMaterials.RegisterMaterial;
import com.studyflow.AI.entity.StudyMaterial;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.exception.NotFoundException;
import com.studyflow.AI.repository.StudyMaterialRepository;
import com.studyflow.AI.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyMaterialService {

    private final StudyMaterialRepository repository;
    private final SubjectRepository subjectRepository;

    @Transactional
    public MaterialResponse register(
            Long userId,
            Long subjectId,
            RegisterMaterial dto
    ) {

        Subject subject = subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        StudyMaterial studyMaterial = new StudyMaterial(dto, subject);

        repository.save(studyMaterial);

        return new MaterialResponse(studyMaterial);
    }

    public MaterialResponse findById(
            Long userId,
            Long subjectId,
            Long materialId
    ) {

        subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        StudyMaterial studyMaterial = repository
                .findByIdAndSubjectId(materialId, subjectId)
                .orElseThrow(
                        () -> new NotFoundException("Material not found")
                );

        return new MaterialResponse(studyMaterial);
    }

    public List<MaterialResponse> findAll(
            Long userId,
            Long subjectId
    ) {

        subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        return repository.findAllBySubjectId(subjectId)
                .stream()
                .map(MaterialResponse::new)
                .toList();
    }

    @Transactional
    public void delete(
            Long userId,
            Long subjectId,
            Long materialId
    ) {

        subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        StudyMaterial studyMaterial = repository
                .findByIdAndSubjectId(materialId, subjectId)
                .orElseThrow(
                        () -> new NotFoundException("Material not found")
                );

        repository.delete(studyMaterial);
    }
}