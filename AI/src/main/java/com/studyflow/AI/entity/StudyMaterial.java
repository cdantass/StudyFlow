package com.studyflow.AI.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "study_materials")
public class StudyMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    private String fileName;

    private String filePath;

    private String contentType;

    private LocalDateTime uploadDate;

    @Column(columnDefinition = "TEXT")
    private String extractedText;

    @OneToMany(
            mappedBy = "studyMaterial",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<Summary> summaries;

    public StudyMaterial(
            Subject subject,
            String fileName,
            String filePath,
            String contentType,
            String extractedText
    ) {
        this.subject = subject;
        this.fileName = fileName;
        this.filePath = filePath;
        this.contentType = contentType;
        this.extractedText = extractedText;
        this.uploadDate = LocalDateTime.now();
    }
}