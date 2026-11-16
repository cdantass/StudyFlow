package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.QuestionDifficulty;
import com.studyflow.AI.entity.enums.StatDimension;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "attempt_stats")
public class AttemptStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private Attempt attempt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatDimension dimension;

    // Preenchido quando dimension = DIFFICULTY
    @Enumerated(EnumType.STRING)
    private QuestionDifficulty difficulty;

    // Id da disciplina ou do assunto quando dimension = DISCIPLINE ou TOPIC
    @Column(name = "ref_id")
    private Long refId;

    @Column(nullable = false)
    private Integer total;

    @Column(nullable = false)
    private Integer correct;
}