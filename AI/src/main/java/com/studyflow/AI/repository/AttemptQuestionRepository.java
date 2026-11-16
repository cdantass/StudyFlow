package com.studyflow.AI.repository;

import com.studyflow.AI.entity.AttemptQuestion;
import com.studyflow.AI.entity.enums.AttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AttemptQuestionRepository extends JpaRepository<AttemptQuestion, Long> {

    List<AttemptQuestion> findByAttemptIdOrderByPositionAsc(Long attemptId);

    Optional<AttemptQuestion> findByAttemptIdAndPosition(Long attemptId, Integer position);

    /** Todas as questões da tentativa, em ordem, já com a questão carregada (sem alternativas). */
    @Query("""
            select aq
            from AttemptQuestion aq
                join fetch aq.question
            where aq.attempt.id = :attemptId
            order by aq.position asc
            """)
    List<AttemptQuestion> findWithQuestionByAttemptId(@Param("attemptId") Long attemptId);

    @Query("""
            select aq
            from AttemptQuestion aq
                join fetch aq.question q
                left join fetch q.alternatives
            where aq.attempt.id = :attemptId
              and aq.position = :position
            """)
    Optional<AttemptQuestion> findWithQuestionByAttemptIdAndPosition(
            @Param("attemptId") Long attemptId,
            @Param("position") Integer position
    );

    /** A questão aparece em alguma tentativa do aluno (qualquer estado). */
    boolean existsByAttemptUserIdAndQuestionId(Long userId, Long questionId);

    /** A questão aparece em uma tentativa do aluno com o estado informado (ex.: FINISHED). */
    boolean existsByAttemptUserIdAndQuestionIdAndAttemptStatus(
            Long userId,
            Long questionId,
            AttemptStatus status
    );

    boolean existsByAttemptIdAndQuestionId(Long attemptId, Long questionId);
}