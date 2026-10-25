package com.studyflow.AI.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "summaries")
public class Summary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(
            name = "study_material_id",
            nullable = false
    )
    private StudyMaterial studyMaterial;

    @Column(columnDefinition = "TEXT")
    private String content;

    private LocalDateTime createdAt;

    public Summary(
            StudyMaterial studyMaterial,
            String content
    ) {
        this.studyMaterial = studyMaterial;
        this.content = content;
        this.createdAt = LocalDateTime.now();
    }
}