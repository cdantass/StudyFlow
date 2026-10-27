package com.studyflow.AI.service;

import com.studyflow.AI.dto.subject.RegisterSubject;
import com.studyflow.AI.dto.subject.SubjectResponse;
import com.studyflow.AI.dto.subject.UpdateSubject;
import com.studyflow.AI.entity.Subject;
import com.studyflow.AI.entity.User;
import com.studyflow.AI.infra.exception.NotFoundException;
import com.studyflow.AI.repository.SubjectRepository;
import com.studyflow.AI.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    @Transactional
    public SubjectResponse register(Long userId, RegisterSubject dto) {

        User user = userRepository.findById(userId)
                .orElseThrow(
                        () -> new NotFoundException("User not found")
                );

        Subject subject = new Subject(dto, user);

        subjectRepository.save(subject);

        return new SubjectResponse(subject);
    }

    public SubjectResponse findById(Long userId, Long subjectId) {

        Subject subject = subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        return new SubjectResponse(subject);
    }

    public List<SubjectResponse> findAll(Long userId) {

        userRepository.findById(userId)
                .orElseThrow(
                        () -> new NotFoundException("User not found")
                );

        return subjectRepository.findAllByUserId(userId)
                .stream()
                .map(SubjectResponse::new)
                .toList();
    }

    @Transactional
    public SubjectResponse update(
            Long userId,
            Long subjectId,
            UpdateSubject dto
    ) {

        Subject subject = subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        subject.setTitle(dto.title());

        return new SubjectResponse(subject);
    }

    @Transactional
    public void delete(Long userId, Long subjectId) {

        Subject subject = subjectRepository
                .findByIdAndUserId(subjectId, userId)
                .orElseThrow(
                        () -> new NotFoundException("Subject not found")
                );

        subjectRepository.delete(subject);
    }
}