package com.studyflow.AI.repository;

import com.studyflow.AI.entity.EnemQuestion;
import com.studyflow.AI.entity.enums.EnemArea;
import com.studyflow.AI.entity.enums.QuestionDifficulty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface EnemQuestionRepository
        extends JpaRepository<EnemQuestion, Long> {

    @Query(
            value = """
                    SELECT *
                    FROM enem_questions question
                    WHERE question.active = TRUE
                      AND (
                            CAST(:area AS VARCHAR) IS NULL
                            OR question.area = CAST(:area AS VARCHAR)
                      )
                      AND (
                            :topic IS NULL
                            OR LOWER(question.topic)
                               LIKE LOWER(CONCAT('%', :topic, '%'))
                      )
                      AND (
                            :year IS NULL
                            OR question.year = :year
                      )
                      AND (
                            CAST(:difficulty AS VARCHAR) IS NULL
                            OR question.difficulty =
                               CAST(:difficulty AS VARCHAR)
                      )
                    ORDER BY RANDOM()
                    LIMIT :quantity
                    """,
            nativeQuery = true
    )
    List<EnemQuestion> findPracticeQuestions(
            @Param("area")
            String area,

            @Param("topic")
            String topic,

            @Param("year")
            Integer year,

            @Param("difficulty")
            String difficulty,

            @Param("quantity")
            Integer quantity
    );

    default List<EnemQuestion> findPracticeQuestions(
            EnemArea area,
            String topic,
            Integer year,
            QuestionDifficulty difficulty,
            Integer quantity
    ) {

        return findPracticeQuestions(
                area == null
                        ? null
                        : area.name(),

                topic == null || topic.isBlank()
                        ? null
                        : topic.trim(),

                year,

                difficulty == null
                        ? null
                        : difficulty.name(),

                quantity
        );
    }
}