package com.studyflow.AI.repository;

import com.studyflow.AI.entity.EnemQuestionAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EnemQuestionAttemptRepository
        extends JpaRepository<
        EnemQuestionAttempt,
        Long
        > {

    List<EnemQuestionAttempt>
    findAllByUserIdOrderByAnsweredAtDesc(
            Long userId
    );

    List<EnemQuestionAttempt>
    findAllByUserIdAndCorrectFalseOrderByAnsweredAtDesc(
            Long userId
    );
}