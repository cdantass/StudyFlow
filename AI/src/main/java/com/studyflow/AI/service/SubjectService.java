package com.studyflow.AI.service;

import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.SubjectRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectRepository subjectRepository;

    private final CurrentUserService currentUserService;

    @Transactional
    public SubjectResponse register(
            RegisterSubject dto
    ) {

        User currentUser =
                currentUserService
                        .getCurrentUser();

        Subject subject =
                new Subject(
                        dto,
                        currentUser
                );

        subjectRepository.save(
                subject
        );

        return new SubjectResponse(
                subject
        );
    }

    public SubjectResponse findById(
            Long subjectId
    ) {

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        Subject subject =
                subjectRepository
                        .findByIdAndUserId(
                                subjectId,
                                currentUserId
                        )
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "Subject not found"
                                        )
                        );

        return new SubjectResponse(
                subject
        );
    }

    public List<SubjectResponse> findAll() {

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        return subjectRepository
                .findAllByUserId(
                        currentUserId
                )
                .stream()
                .map(
                        SubjectResponse::new
                )
                .toList();
    }

    @Transactional
    public SubjectResponse update(
            Long subjectId,
            UpdateSubject dto
    ) {

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        Subject subject =
                subjectRepository
                        .findByIdAndUserId(
                                subjectId,
                                currentUserId
                        )
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "Subject not found"
                                        )
                        );

        subject.setTitle(
                dto.title()
        );

        return new SubjectResponse(
                subject
        );
    }

    @Transactional
    public void delete(
            Long subjectId
    ) {

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        Subject subject =
                subjectRepository
                        .findByIdAndUserId(
                                subjectId,
                                currentUserId
                        )
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "Subject not found"
                                        )
                        );

        subjectRepository.delete(
                subject
        );
    }
}