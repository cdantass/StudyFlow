package com.studyflow.AI.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "attempt_answers")
public class AttemptAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_question_id", nullable = false, unique = true)
    private AttemptQuestion attemptQuestion;

    @Column(name = "selected_label", nullable = false, length = 1)
    private String selectedLabel;

    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt;

    @Column(name = "time_spent_seconds", nullable = false)
    private Integer timeSpentSeconds = 0;

    @Column(name = "change_count", nullable = false)
    private Integer changeCount = 0;

    // Só é preenchido na finalização da tentativa.
    @Column(name = "is_correct")
    private Boolean correct;
}