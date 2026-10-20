package com.studyflow.AI.entity;

import com.studyflow.AI.dto.StudyMaterials.RegisterMaterial;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(name = "materials")
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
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

    public StudyMaterial(RegisterMaterial dto, Subject subject){
        this.subject = subject;
        this.fileName = dto.fileName();
        this.filePath = dto.filePath();
        this.contentType = dto.contentType();
        this.uploadDate = LocalDateTime.now();
    }
}