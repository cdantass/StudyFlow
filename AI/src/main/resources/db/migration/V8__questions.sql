CREATE TABLE exams (
                       id               BIGSERIAL PRIMARY KEY,
                       year             INTEGER      NOT NULL,
                       application_type VARCHAR(20)  NOT NULL,
                       day              INTEGER      NOT NULL,
                       booklet_color    VARCHAR(30)  NOT NULL,
                       booklet_code     VARCHAR(30),
                       source_url       TEXT,
                       created_at       TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       CONSTRAINT ck_exam_application_type CHECK (application_type IN ('REGULAR', 'PPL', 'REAPPLICATION', 'DIGITAL')),
                       CONSTRAINT ck_exam_day CHECK (day IN (1, 2)),
    CONSTRAINT uq_exam UNIQUE (year, application_type, day, booklet_color)
);

CREATE TABLE questions (
                           id              BIGSERIAL PRIMARY KEY,
                           origin          VARCHAR(20)  NOT NULL,
                           exam_id         BIGINT REFERENCES exams (id) ON DELETE RESTRICT,
                           original_number INTEGER,
                           area            VARCHAR(30)  NOT NULL,
                           difficulty      VARCHAR(20),
                           status          VARCHAR(20)  NOT NULL,
                           support_text    TEXT,
                           statement       TEXT         NOT NULL,
                           correct_label   VARCHAR(1),
                           competency      VARCHAR(100),
                           skill           VARCHAR(100),
                           created_by      BIGINT REFERENCES users (id) ON DELETE SET NULL,
                           approved_by     BIGINT REFERENCES users (id) ON DELETE SET NULL,
                           approved_at     TIMESTAMPTZ,
                           version         BIGINT       NOT NULL DEFAULT 0,
                           created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

                           CONSTRAINT ck_question_origin CHECK (origin IN ('OFFICIAL', 'FLOW')),
                           CONSTRAINT ck_question_area CHECK (
                               area IN ('LINGUAGENS', 'MATEMATICA', 'CIENCIAS_HUMANAS', 'CIENCIAS_NATUREZA')
                               ),
                           CONSTRAINT ck_question_difficulty CHECK (difficulty IS NULL OR difficulty IN ('EASY', 'MEDIUM', 'HARD')),
                           CONSTRAINT ck_question_status CHECK (
                               status IN ('IMPORTED', 'AI_CLASSIFIED', 'PENDING_REVIEW', 'APPROVED', 'REJECTED', 'DISABLED', 'ANNULLED')
                               ),
                           CONSTRAINT ck_question_correct_label CHECK (correct_label IS NULL OR correct_label IN ('A', 'B', 'C', 'D', 'E')),
                           CONSTRAINT ck_question_official_exam CHECK (origin <> 'OFFICIAL' OR exam_id IS NOT NULL),
                           CONSTRAINT ck_question_approved_complete CHECK (
                               status <> 'APPROVED' OR (difficulty IS NOT NULL AND correct_label IS NOT NULL)
                               ),
                           CONSTRAINT uq_question_exam_number UNIQUE (exam_id, original_number)
);

CREATE INDEX idx_questions_pool ON questions (status, origin, difficulty);
CREATE INDEX idx_questions_exam ON questions (exam_id);

CREATE TABLE question_alternatives (
                                       id          BIGSERIAL PRIMARY KEY,
                                       question_id BIGINT      NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                       label       VARCHAR(1)  NOT NULL,
                                       text        TEXT        NOT NULL,
                                       explanation TEXT,

                                       CONSTRAINT ck_alternative_label CHECK (label IN ('A', 'B', 'C', 'D', 'E')),
                                       CONSTRAINT uq_alternative_label UNIQUE (question_id, label)
);

CREATE TABLE question_media (
                                id                BIGSERIAL PRIMARY KEY,
                                question_id       BIGINT       NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                kind              VARCHAR(20)  NOT NULL,
                                placement         VARCHAR(20)  NOT NULL,
                                alternative_label VARCHAR(1),
                                storage_key       VARCHAR(100) NOT NULL UNIQUE,
                                content_type      VARCHAR(100) NOT NULL,
                                alt_text          TEXT,
                                position          INTEGER      NOT NULL DEFAULT 0,

                                CONSTRAINT ck_media_kind CHECK (kind IN ('IMAGE', 'TABLE', 'CHART')),
                                CONSTRAINT ck_media_placement CHECK (placement IN ('SUPPORT', 'STATEMENT', 'ALTERNATIVE')),
                                CONSTRAINT ck_media_alt_label CHECK (alternative_label IS NULL OR alternative_label IN ('A', 'B', 'C', 'D', 'E'))
);

CREATE INDEX idx_media_question ON question_media (question_id);

CREATE TABLE question_topics (
                                 id          BIGSERIAL PRIMARY KEY,
                                 question_id BIGINT  NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                 topic_id    BIGINT  NOT NULL REFERENCES topics (id) ON DELETE RESTRICT,
                                 is_primary  BOOLEAN NOT NULL DEFAULT FALSE,

                                 CONSTRAINT uq_question_topic UNIQUE (question_id, topic_id)
);

CREATE UNIQUE INDEX uq_question_primary_topic ON question_topics (question_id) WHERE is_primary;
CREATE INDEX idx_question_topics_topic ON question_topics (topic_id, question_id);

CREATE TABLE question_solutions (
                                    id                  BIGSERIAL PRIMARY KEY,
                                    question_id         BIGINT      NOT NULL UNIQUE REFERENCES questions (id) ON DELETE CASCADE,
                                    summary             TEXT,
                                    full_text           TEXT,
                                    correct_explanation TEXT,
                                    reviewed_by         BIGINT REFERENCES users (id) ON DELETE SET NULL,
                                    reviewed_at         TIMESTAMPTZ,
                                    created_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    updated_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE question_solution_topics (
                                          solution_id BIGINT NOT NULL REFERENCES question_solutions (id) ON DELETE CASCADE,
                                          topic_id    BIGINT NOT NULL REFERENCES topics (id) ON DELETE RESTRICT,

                                          PRIMARY KEY (solution_id, topic_id)
);

CREATE TABLE classification_reviews (
                                        id                         BIGSERIAL PRIMARY KEY,
                                        question_id                BIGINT       NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                        model                      VARCHAR(100) NOT NULL,
                                        suggested_area             VARCHAR(30),
                                        suggested_primary_topic_id BIGINT REFERENCES topics (id) ON DELETE SET NULL,
                                        suggested_difficulty       VARCHAR(20),
                                        suggested_competency       VARCHAR(100),
                                        suggested_skill            VARCHAR(100),
                                        justification              TEXT,
                                        confidence                 DOUBLE PRECISION,
                                        status                     VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
                                        reviewed_by                BIGINT REFERENCES users (id) ON DELETE SET NULL,
                                        reviewed_at                TIMESTAMPTZ,
                                        raw_response               TEXT,
                                        created_at                 TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                        CONSTRAINT ck_classification_status CHECK (status IN ('PENDING', 'ACCEPTED', 'EDITED', 'REJECTED')),
                                        CONSTRAINT ck_classification_difficulty CHECK (
                                            suggested_difficulty IS NULL OR suggested_difficulty IN ('EASY', 'MEDIUM', 'HARD')
                                            ),
                                        CONSTRAINT ck_classification_confidence CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
);

CREATE INDEX idx_classification_question ON classification_reviews (question_id);
CREATE INDEX idx_classification_status ON classification_reviews (status);

CREATE TABLE classification_secondary_topics (
                                                 review_id BIGINT NOT NULL REFERENCES classification_reviews (id) ON DELETE CASCADE,
                                                 topic_id  BIGINT NOT NULL REFERENCES topics (id) ON DELETE CASCADE,

                                                 PRIMARY KEY (review_id, topic_id)
);

CREATE TABLE generated_questions (
                                     id                   BIGSERIAL PRIMARY KEY,
                                     question_id          BIGINT       NOT NULL UNIQUE REFERENCES questions (id) ON DELETE CASCADE,
                                     model                VARCHAR(100) NOT NULL,
                                     prompt_version       VARCHAR(50)  NOT NULL,
                                     requested_discipline BIGINT REFERENCES disciplines (id) ON DELETE SET NULL,
                                     requested_topic      BIGINT REFERENCES topics (id) ON DELETE SET NULL,
                                     requested_difficulty VARCHAR(20),
                                     validation_notes     TEXT,
                                     created_at           TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                     CONSTRAINT ck_generated_difficulty CHECK (
                                         requested_difficulty IS NULL OR requested_difficulty IN ('EASY', 'MEDIUM', 'HARD')
                                         )
);

CREATE TABLE question_answer_key_changes (
                                             id                    BIGSERIAL PRIMARY KEY,
                                             question_id           BIGINT      NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
                                             old_label             VARCHAR(1),
                                             new_label             VARCHAR(1)  NOT NULL,
                                             changed_by            BIGINT REFERENCES users (id) ON DELETE SET NULL,
                                             reason                TEXT,
                                             attempts_recalculated INTEGER     NOT NULL DEFAULT 0,
                                             changed_at            TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                             CONSTRAINT ck_key_change_new CHECK (new_label IN ('A', 'B', 'C', 'D', 'E')),
                                             CONSTRAINT ck_key_change_old CHECK (old_label IS NULL OR old_label IN ('A', 'B', 'C', 'D', 'E'))
);

CREATE INDEX idx_key_changes_question ON question_answer_key_changes (question_id);