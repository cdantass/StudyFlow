-- ==========================================
-- V9 - Tentativas, questões sorteadas, respostas e estatísticas
-- ==========================================

CREATE TABLE attempts (
                          id                   BIGSERIAL PRIMARY KEY,
                          user_id              BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                          origin               VARCHAR(20) NOT NULL,
                          difficulty_choice    VARCHAR(20) NOT NULL,
                          requested_quantity   INTEGER     NOT NULL,
                          status               VARCHAR(20) NOT NULL,
                          started_at           TIMESTAMPTZ NOT NULL,
                          paused_at            TIMESTAMPTZ,
                          resumed_at           TIMESTAMPTZ,
                          total_paused_seconds BIGINT      NOT NULL DEFAULT 0,
                          finished_at          TIMESTAMPTZ,
                          effective_seconds    BIGINT,
                          correct_count        INTEGER,
                          total_count          INTEGER,
                          version              BIGINT      NOT NULL DEFAULT 0,
                          created_at           TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                          CONSTRAINT ck_attempt_origin CHECK (origin IN ('OFFICIAL', 'FLOW')),
                          CONSTRAINT ck_attempt_difficulty CHECK (difficulty_choice IN ('EASY', 'MEDIUM', 'HARD', 'MIXED')),
                          CONSTRAINT ck_attempt_status CHECK (status IN ('IN_PROGRESS', 'PAUSED', 'FINISHED', 'ABANDONED')),
                          CONSTRAINT ck_attempt_quantity CHECK (requested_quantity > 0),
                          CONSTRAINT ck_attempt_paused_at CHECK ((status = 'PAUSED') = (paused_at IS NOT NULL)),
                          CONSTRAINT ck_attempt_paused_seconds CHECK (total_paused_seconds >= 0)
);

-- Uma única tentativa ativa (em andamento ou pausada) por aluno, imposta pelo banco
CREATE UNIQUE INDEX uq_attempt_one_active
    ON attempts (user_id)
    WHERE status IN ('IN_PROGRESS', 'PAUSED');

CREATE INDEX idx_attempts_user_finished ON attempts (user_id, finished_at DESC);

CREATE TABLE attempt_topics (
                                attempt_id BIGINT NOT NULL REFERENCES attempts (id) ON DELETE CASCADE,
                                topic_id   BIGINT NOT NULL REFERENCES topics (id) ON DELETE RESTRICT,

                                PRIMARY KEY (attempt_id, topic_id)
);

CREATE TABLE attempt_questions (
                                   id                     BIGSERIAL PRIMARY KEY,
                                   attempt_id             BIGINT      NOT NULL REFERENCES attempts (id) ON DELETE CASCADE,
                                   question_id            BIGINT      NOT NULL REFERENCES questions (id) ON DELETE RESTRICT,
                                   position               INTEGER     NOT NULL,
                                   difficulty_snapshot    VARCHAR(20) NOT NULL,
                                   discipline_id_snapshot BIGINT REFERENCES disciplines (id) ON DELETE SET NULL,
                                   topic_id_snapshot      BIGINT REFERENCES topics (id) ON DELETE SET NULL,

                                   CONSTRAINT ck_attempt_question_difficulty CHECK (difficulty_snapshot IN ('EASY', 'MEDIUM', 'HARD')),
                                   CONSTRAINT uq_attempt_question_position UNIQUE (attempt_id, position),
                                   CONSTRAINT uq_attempt_question_question UNIQUE (attempt_id, question_id)
);

CREATE INDEX idx_attempt_questions_question ON attempt_questions (question_id);

CREATE TABLE attempt_answers (
                                 id                  BIGSERIAL PRIMARY KEY,
                                 attempt_question_id BIGINT      NOT NULL UNIQUE REFERENCES attempt_questions (id) ON DELETE CASCADE,
                                 selected_label      VARCHAR(1)  NOT NULL,
                                 answered_at         TIMESTAMPTZ NOT NULL,
                                 time_spent_seconds  INTEGER     NOT NULL DEFAULT 0,
                                 change_count        INTEGER     NOT NULL DEFAULT 0,
                                 is_correct          BOOLEAN,

                                 CONSTRAINT ck_answer_label CHECK (selected_label IN ('A', 'B', 'C', 'D', 'E')),
                                 CONSTRAINT ck_answer_time CHECK (time_spent_seconds >= 0),
                                 CONSTRAINT ck_answer_changes CHECK (change_count >= 0)
);

CREATE TABLE attempt_stats (
                               id         BIGSERIAL PRIMARY KEY,
                               attempt_id BIGINT      NOT NULL REFERENCES attempts (id) ON DELETE CASCADE,
                               dimension  VARCHAR(20) NOT NULL,
                               difficulty VARCHAR(20),
                               ref_id     BIGINT,
                               total      INTEGER     NOT NULL,
                               correct    INTEGER     NOT NULL,

                               CONSTRAINT ck_stat_dimension CHECK (dimension IN ('DIFFICULTY', 'DISCIPLINE', 'TOPIC')),
                               CONSTRAINT ck_stat_difficulty CHECK (difficulty IS NULL OR difficulty IN ('EASY', 'MEDIUM', 'HARD')),
                               CONSTRAINT ck_stat_key CHECK (
                                   (dimension = 'DIFFICULTY' AND difficulty IS NOT NULL AND ref_id IS NULL)
                                       OR (dimension <> 'DIFFICULTY' AND difficulty IS NULL AND ref_id IS NOT NULL)
                                   ),
                               CONSTRAINT ck_stat_counts CHECK (total >= 0 AND correct >= 0 AND correct <= total)
);

CREATE INDEX idx_attempt_stats_attempt ON attempt_stats (attempt_id);
CREATE INDEX idx_attempt_stats_dimension ON attempt_stats (dimension, ref_id);