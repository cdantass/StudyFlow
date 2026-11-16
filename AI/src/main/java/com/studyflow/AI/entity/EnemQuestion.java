package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "enem_questions")
public class EnemQuestion {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @Column(nullable = false)
    private Integer year;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnemArea area;

    @Column(nullable = false)
    private String topic;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionDifficulty difficulty;

    @Column(
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String statement;

    @Column(
            name = "supporting_text",
            columnDefinition = "TEXT"
    )
    private String supportingText;

    @Column(
            name = "image_url",
            columnDefinition = "TEXT"
    )
    private String imageUrl;

    @Column(
            name = "option_a",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String optionA;

    @Column(
            name = "option_b",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String optionB;

    @Column(
            name = "option_c",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String optionC;

    @Column(
            name = "option_d",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String optionD;

    @Column(
            name = "option_e",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String optionE;

    @Column(
            name = "correct_answer",
            nullable = false,
            length = 1
    )
    private String correctAnswer;

    @Column(
            name = "official_explanation",
            columnDefinition = "TEXT"
    )
    private String officialExplanation;

    @Column(nullable = false)
    private String source;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(
            name = "created_at",
            nullable = false
    )
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (active == null) {
            active = true;
        }
    }
}