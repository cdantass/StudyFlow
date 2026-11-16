package com.studyflow.AI.entity;

import com.studyflow.AI.entity.enums.QuestionDifficulty;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
@Table(name = "attempt_questions")
public class AttemptQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private Attempt attempt;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(nullable = false)
    private Integer position;

    // Fotos tiradas no sorteio: reclassificar a questão depois não altera o histórico.
    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_snapshot", nullable = false)
    private QuestionDifficulty difficultySnapshot;

    @Column(name = "discipline_id_snapshot")
    private Long disciplineIdSnapshot;

    @Column(name = "topic_id_snapshot")
    private Long topicIdSnapshot;
}