package com.studyflow.AI.repository.projection;

/** Uma linha por (questão, assunto) do pool de questões aprovadas. */
public interface PoolRow {

    Long getQuestionId();

    String getDifficulty();

    Long getTopicId();

    Boolean getIsPrimary();

    Long getDisciplineId();
}