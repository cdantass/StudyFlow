package com.studyflow.AI.service;

import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.SubjectRepository;
import com.studyflow.AI.security.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SubjectOwnershipService {

    private final SubjectRepository repository;

    private final CurrentUserService currentUserService;

    public Subject validateOwner(
            Long subjectId
    ) {

        Subject subject =
                repository.findById(subjectId)
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "Subject not found"
                                        )
                        );

        Long currentUserId =
                currentUserService
                        .getCurrentUser()
                        .getId();

        if (
                !subject.getUser()
                        .getId()
                        .equals(
                                currentUserId
                        )
        ) {

            throw new SecurityException(
                    "Access denied"
            );
        }

        return subject;
    }
}
