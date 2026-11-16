package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.ClassificationStatus;
import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "classification_reviews")
public class ClassificationReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false)
    private String model;

    @Enumerated(EnumType.STRING)
    @Column(name = "suggested_area")
    private EnemArea suggestedArea;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_primary_topic_id")
    private Topic suggestedPrimaryTopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "suggested_difficulty")
    private QuestionDifficulty suggestedDifficulty;

    @Column(name = "suggested_competency")
    private String suggestedCompetency;

    @Column(name = "suggested_skill")
    private String suggestedSkill;

    @Column(columnDefinition = "TEXT")
    private String justification;

    private Double confidence;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClassificationStatus status = ClassificationStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "raw_response", columnDefinition = "TEXT")
    private String rawResponse;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(
            name = "classification_secondary_topics",
            joinColumns = @JoinColumn(name = "review_id")
    )
    @Column(name = "topic_id")
    private Set<Long> suggestedSecondaryTopicIds = new HashSet<>();

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}