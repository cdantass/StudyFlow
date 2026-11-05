package com.studyflow.AI.entity;

import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class StudyMetric {

    private Long id;

    private Long userId;

    private Long subjectId;

    private Long questionId;

    private Boolean correct;

    private Integer responseTime;

    private LocalDateTime createdAt;
}