package com.studyflow.AI.repository;

import com.studyflow.AI.entity.FavoriteQuestion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface FavoriteQuestionRepository extends JpaRepository<FavoriteQuestion, Long> {

    boolean existsByUserIdAndQuestionId(Long userId, Long questionId);

    Optional<FavoriteQuestion> findByUserIdAndQuestionId(Long userId, Long questionId);

    long deleteByUserIdAndQuestionId(Long userId, Long questionId);

    @Query("""
            select f.question.id
            from FavoriteQuestion f
            where f.user.id = :userId
              and f.question.id in :questionIds
            """)
    Set<Long> findFavoriteQuestionIds(
            @Param("userId") Long userId,
            @Param("questionIds") Collection<Long> questionIds
    );

    @EntityGraph(attributePaths = "question")
    Page<FavoriteQuestion> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}