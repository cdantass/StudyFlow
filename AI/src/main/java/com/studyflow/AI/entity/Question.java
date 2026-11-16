package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.QuestionOrigin;
import com.studyflow.AI.entity.enums.QuestionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionOrigin origin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    @Column(name = "original_number")
    private Integer originalNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnemArea area;

    @Enumerated(EnumType.STRING)
    private QuestionDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionStatus status = QuestionStatus.IMPORTED;

    @Column(name = "support_text", columnDefinition = "TEXT")
    private String supportText;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String statement;

    @Column(name = "correct_label", length = 1)
    private String correctLabel;

    private String competency;

    private String skill;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approved_by")
    private User approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("label ASC")
    private List<QuestionAlternative> alternatives = new ArrayList<>();

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QuestionTopic> topics = new ArrayList<>();

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<QuestionMedia> media = new ArrayList<>();

    public void addAlternative(QuestionAlternative alternative) {
        alternative.setQuestion(this);
        alternatives.add(alternative);
    }

    public void addTopic(Topic topic, boolean primary) {
        QuestionTopic link = new QuestionTopic();
        link.setQuestion(this);
        link.setTopic(topic);
        link.setPrimary(primary);
        topics.add(link);
    }

    public void addMedia(QuestionMedia item) {
        item.setQuestion(this);
        media.add(item);
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }
}