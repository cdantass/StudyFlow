package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Attempt;
import com.studyflow.AI.entity.enums.AttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    /** Sempre filtra pelo dono: tentativa de outro aluno é indistinguível de inexistente. */
    Optional<Attempt> findByIdAndUserId(Long id, Long userId);

    Optional<Attempt> findFirstByUserIdAndStatusIn(Long userId, Collection<AttemptStatus> statuses);

    /** Trava a linha para pausar, responder e finalizar sem corrida. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Attempt a where a.id = :id and a.user.id = :userId")
    Optional<Attempt> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    Page<Attempt> findByUserIdAndStatusOrderByFinishedAtDesc(
            Long userId,
            AttemptStatus status,
            Pageable pageable
    );

    List<Attempt> findByUserIdAndStatusOrderByFinishedAtAsc(Long userId, AttemptStatus status);

    /** Tentativas finalizadas que contêm a questão (usado no recálculo após correção de gabarito). */
    @Query("""
            select distinct aq.attempt
            from AttemptQuestion aq
            where aq.question.id = :questionId
              and aq.attempt.status = :status
            """)
    List<Attempt> findByQuestionIdAndStatus(
            @Param("questionId") Long questionId,
            @Param("status") AttemptStatus status
    );
}