package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.MediaKind;
import com.studyflow.AI.entity.enums.MediaPlacement;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "question_media")
public class QuestionMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaKind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaPlacement placement;

    @Column(name = "alternative_label", length = 1)
    private String alternativeLabel;

    @Column(name = "storage_key", nullable = false, unique = true)
    private String storageKey;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "alt_text", columnDefinition = "TEXT")
    private String altText;

    @Column(nullable = false)
    private Integer position = 0;
}