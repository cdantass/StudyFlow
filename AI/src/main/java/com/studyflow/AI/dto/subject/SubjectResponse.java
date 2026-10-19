package com.studyflow.AI.dto.subject;

import com.studyflow.AI.entity.Subject;

public record SubjectResponse(Long id, String title, Long userId) {
    public SubjectResponse(Subject subject) {
        this(
                subject.getId(),
                subject.getTitle(),
                subject.getUser().getId()
        );
    }
}