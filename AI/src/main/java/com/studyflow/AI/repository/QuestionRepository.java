package com.studyflow.AI.repository;

import com.studyflow.AI.entity.Question;
import com.studyflow.AI.repository.projection.PoolRow;
import com.studyflow.AI.repository.projection.TopicDifficultyCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuestionRepository
        extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {

    @Query("select distinct q from Question q left join fetch q.alternatives where q.id = :id")
    Optional<Question> findWithAlternativesById(@Param("id") Long id);

    @Query("select distinct q from Question q left join fetch q.alternatives where q.id in :ids")
    List<Question> findAllWithAlternativesByIdIn(@Param("ids") Collection<Long> ids);

    /**
     * Pool de questões APROVADAS de uma origem que possuem algum dos assuntos pedidos.
     * Retorna só colunas leves; a dificuldade é filtrada em Java pelo QuestionSelector.
     */
    @Query(value = """
            SELECT q.id            AS "questionId",
                   q.difficulty    AS "difficulty",
                   qt.topic_id     AS "topicId",
                   qt.is_primary   AS "isPrimary",
                   t.discipline_id AS "disciplineId"
            FROM question_topics qt
                JOIN questions q ON q.id = qt.question_id
                JOIN topics t ON t.id = qt.topic_id
            WHERE q.status = 'APPROVED'
              AND q.origin = :origin
              AND qt.topic_id IN (:topicIds)
            """, nativeQuery = true)
    List<PoolRow> findApprovedPoolRows(
            @Param("origin") String origin,
            @Param("topicIds") Collection<Long> topicIds
    );

    /** Contagem de questões aprovadas por assunto e dificuldade (catálogo). */
    @Query(value = """
            SELECT qt.topic_id AS "topicId",
                   q.difficulty AS "difficulty",
                   COUNT(*)     AS "total"
            FROM question_topics qt
                JOIN questions q ON q.id = qt.question_id
            WHERE q.status = 'APPROVED'
              AND q.origin = :origin
            GROUP BY qt.topic_id, q.difficulty
            """, nativeQuery = true)
    List<TopicDifficultyCount> countApprovedByTopicAndDifficulty(@Param("origin") String origin);
}