package com.studyflow.AI.repository;

import com.studyflow.AI.entity.AttemptAnswer;
import com.studyflow.AI.repository.projection.AnswerHistoryRow;
import com.studyflow.AI.entity.enums.AttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {

    Optional<AttemptAnswer> findByAttemptQuestionId(Long attemptQuestionId);

    List<AttemptAnswer> findByAttemptQuestionAttemptId(Long attemptId);

    long countByAttemptQuestionAttemptId(Long attemptId);

    @Query("""
            select aq.position
            from AttemptAnswer aa join aa.attemptQuestion aq
            where aq.attempt.id = :attemptId
            """)
    List<Integer> findAnsweredPositions(@Param("attemptId") Long attemptId);

    @Query("""
            select aq.position
            from AttemptQuestion aq
            where aq.attempt.id = :attemptId
              and not exists (select aa.id from AttemptAnswer aa where aa.attemptQuestion = aq)
            order by aq.position asc
            """)
    List<Integer> findPendingPositions(@Param("attemptId") Long attemptId);

    /**
     * Histórico do aluno nas questões informadas.
     * Ordenado pela data real da resposta, da mais recente para a mais antiga.
     */
    @Query("""
        select aq.question.id as questionId,
               aa.correct     as correct,
               aa.answeredAt  as answeredAt
        from AttemptAnswer aa
            join aa.attemptQuestion aq
            join aq.attempt a
        where a.user.id = :userId
          and a.status = :status
          and aq.question.id in :questionIds
        order by aa.answeredAt desc, aa.id desc
        """)
    List<AnswerHistoryRow> findHistory(
            @Param("userId") Long userId,
            @Param("status") AttemptStatus status,
            @Param("questionIds") Collection<Long> questionIds
    );
}