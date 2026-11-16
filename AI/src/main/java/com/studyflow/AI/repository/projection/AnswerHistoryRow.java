package com.studyflow.AI.repository.projection;

import java.time.Instant;

/** Resposta do aluno em uma tentativa finalizada (mais recente primeiro). */
public interface AnswerHistoryRow {

    Long getQuestionId();

    Boolean getCorrect();

    Instant getAnsweredAt();
}