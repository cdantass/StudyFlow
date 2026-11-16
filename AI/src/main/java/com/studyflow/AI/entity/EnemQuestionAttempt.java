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
@Table(name = "enem_question_attempts")
public class EnemQuestionAttempt {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    @ManyToOne(
            optional = false,
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "user_id",
            nullable = false
    )
    private User user;

    @ManyToOne(
            optional = false,
            fetch = FetchType.LAZY
    )
    @JoinColumn(
            name = "question_id",
            nullable = false
    )
    private EnemQuestion question;

    @Column(
            name = "user_answer",
            nullable = false,
            length = 1
    )
    private String userAnswer;

    @Column(nullable = false)
    private Boolean correct;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Column(
            name = "answered_at",
            nullable = false
    )
    private LocalDateTime answeredAt;
}