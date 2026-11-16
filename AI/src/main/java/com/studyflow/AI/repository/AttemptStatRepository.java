package com.studyflow.AI.repository;

import com.studyflow.AI.entity.AttemptStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AttemptStatRepository extends JpaRepository<AttemptStat, Long> {

    List<AttemptStat> findByAttemptId(Long attemptId);

    List<AttemptStat> findByAttemptIdIn(Collection<Long> attemptIds);

    @Modifying
    @Query("delete from AttemptStat s where s.attempt.id = :attemptId")
    void removeByAttemptId(@Param("attemptId") Long attemptId);
}