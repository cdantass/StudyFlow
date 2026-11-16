-- ==========================================
-- V10 - Favoritos, revisão de erros e contestações
-- ==========================================

CREATE TABLE favorite_questions (
                                    id          BIGSERIAL PRIMARY KEY,
                                    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                    question_id BIGINT      NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                    CONSTRAINT uq_favorite_user_question UNIQUE (user_id, question_id)
);

CREATE TABLE question_reviews (
                                  id              BIGSERIAL PRIMARY KEY,
                                  user_id         BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                  question_id     BIGINT      NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                  status          VARCHAR(20) NOT NULL,
                                  wrong_count     INTEGER     NOT NULL DEFAULT 1,
                                  first_wrong_at  TIMESTAMPTZ NOT NULL,
                                  last_wrong_at   TIMESTAMPTZ NOT NULL,
                                  reviewed_at     TIMESTAMPTZ,
                                  last_attempt_id BIGINT REFERENCES attempts (id) ON DELETE SET NULL,

                                  CONSTRAINT ck_review_status CHECK (status IN ('PENDING', 'REVIEWED')),
                                  CONSTRAINT uq_review_user_question UNIQUE (user_id, question_id)
);

CREATE INDEX idx_reviews_user_status ON question_reviews (user_id, status);

CREATE TABLE question_reports (
                                  id             BIGSERIAL PRIMARY KEY,
                                  user_id        BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                  question_id    BIGINT      NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                  attempt_id     BIGINT REFERENCES attempts (id) ON DELETE SET NULL,
                                  reason         VARCHAR(40) NOT NULL,
                                  comment        TEXT,
                                  status         VARCHAR(20) NOT NULL DEFAULT 'OPEN',
                                  admin_response TEXT,
                                  handled_by     BIGINT REFERENCES users (id) ON DELETE SET NULL,
                                  handled_at     TIMESTAMPTZ,
                                  created_at     TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                  CONSTRAINT ck_report_reason CHECK (reason IN (
                                                                                'INCORRECT_ANSWER_KEY', 'INCORRECT_SOLUTION', 'INCOMPLETE_STATEMENT', 'UNREADABLE_IMAGE',
                                                                                'DUPLICATE_ALTERNATIVES', 'WRONG_CLASSIFICATION', 'WRONG_DIFFICULTY', 'OTHER'
                                      )),
                                  CONSTRAINT ck_report_status CHECK (status IN ('OPEN', 'IN_REVIEW', 'ACCEPTED', 'REJECTED'))
);

-- Um aluno só mantém uma contestação aberta por questão (evita spam)
CREATE UNIQUE INDEX uq_report_one_open
    ON question_reports (user_id, question_id)
    WHERE status IN ('OPEN', 'IN_REVIEW');

CREATE INDEX idx_reports_status ON question_reports (status, created_at DESC);
CREATE INDEX idx_reports_question ON question_reports (question_id);