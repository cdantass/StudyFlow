package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.ExamApplicationType;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "exams")
public class Exam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer year;

    @Enumerated(EnumType.STRING)
    @Column(name = "application_type", nullable = false)
    private ExamApplicationType applicationType;

    @Column(nullable = false)
    private Integer day;

    @Column(name = "booklet_color", nullable = false)
    private String bookletColor;

    @Column(name = "booklet_code")
    private String bookletCode;

    @Column(name = "source_url", columnDefinition = "TEXT")
    private String sourceUrl;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}