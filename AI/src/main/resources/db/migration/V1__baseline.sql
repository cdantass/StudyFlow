-- StudyFlow AI - baseline (PostgreSQL)

CREATE TABLE users (
                       id       BIGSERIAL PRIMARY KEY,
                       name     VARCHAR(255) NOT NULL,
                       email    VARCHAR(255) NOT NULL UNIQUE,
                       password VARCHAR(255) NOT NULL,
                       active   BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE subjects (
                          id      BIGSERIAL PRIMARY KEY,
                          user_id BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                          title   VARCHAR(255) NOT NULL
);

CREATE TABLE study_materials (
                                 id             BIGSERIAL PRIMARY KEY,
                                 subject_id     BIGINT       NOT NULL REFERENCES subjects (id) ON DELETE CASCADE,
                                 file_name      VARCHAR(255) NOT NULL,
                                 file_path      TEXT         NOT NULL,
                                 content_type   VARCHAR(255) NOT NULL,
                                 upload_date    TIMESTAMP    NOT NULL,
                                 extracted_text TEXT
);

CREATE TABLE summaries (
                           id                BIGSERIAL PRIMARY KEY,
                           study_material_id BIGINT    NOT NULL REFERENCES study_materials (id) ON DELETE CASCADE,
                           content           TEXT      NOT NULL,
                           created_at        TIMESTAMP NOT NULL
);

CREATE TABLE material_chunks (
                                 id          BIGSERIAL PRIMARY KEY,
                                 material_id BIGINT  NOT NULL REFERENCES study_materials (id) ON DELETE CASCADE,
                                 chunk_index INTEGER NOT NULL,
                                 content     TEXT    NOT NULL,
                                 embedding   TEXT
);

CREATE TABLE flashcards (
                            id         BIGSERIAL PRIMARY KEY,
                            subject_id BIGINT NOT NULL REFERENCES subjects (id) ON DELETE CASCADE,
                            question   TEXT   NOT NULL,
                            answer     TEXT   NOT NULL
);

CREATE TABLE quiz_sessions (
                               id              BIGSERIAL PRIMARY KEY,
                               subject_id      BIGINT REFERENCES subjects (id) ON DELETE CASCADE,
                               difficulty      VARCHAR(255),
                               total_questions INTEGER,
                               score           INTEGER,
                               created_at      TIMESTAMP
);

CREATE TABLE quiz_questions (
                                id             BIGSERIAL PRIMARY KEY,
                                session_id     BIGINT REFERENCES quiz_sessions (id) ON DELETE CASCADE,
                                topic          VARCHAR(255),
                                question       TEXT,
                                option_a       TEXT,
                                option_b       TEXT,
                                option_c       TEXT,
                                option_d       TEXT,
                                correct_answer VARCHAR(255)
);

CREATE TABLE quiz_attempts (
                               id          BIGSERIAL PRIMARY KEY,
                               question_id BIGINT    NOT NULL REFERENCES quiz_questions (id) ON DELETE CASCADE,
                               user_answer VARCHAR(255),
                               correct     BOOLEAN   NOT NULL,
                               answered_at TIMESTAMP NOT NULL
);

CREATE TABLE study_profiles (
                                id                    BIGSERIAL PRIMARY KEY,
                                user_id               BIGINT UNIQUE NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                total_questions       INTEGER          DEFAULT 0,
                                total_correct_answers INTEGER          DEFAULT 0,
                                overall_accuracy      DOUBLE PRECISION DEFAULT 0,
                                strongest_topic       VARCHAR(255),
                                weakest_topic         VARCHAR(255)
);

CREATE TABLE tutor_sessions (
                                id         BIGSERIAL PRIMARY KEY,
                                user_id    BIGINT REFERENCES users (id) ON DELETE CASCADE,
                                subject_id BIGINT REFERENCES subjects (id) ON DELETE CASCADE,
                                mode       VARCHAR(255),
                                state      VARCHAR(255),
                                difficulty VARCHAR(255),
                                quantity   INTEGER
);

CREATE TABLE chat_sessions (
                               id         BIGSERIAL PRIMARY KEY,
                               subject_id BIGINT REFERENCES subjects (id) ON DELETE CASCADE,
                               created_at TIMESTAMP
);

CREATE TABLE chat_messages (
                               id         BIGSERIAL PRIMARY KEY,
                               session_id BIGINT REFERENCES chat_sessions (id) ON DELETE CASCADE,
                               role       VARCHAR(255),
                               content    TEXT,
                               created_at TIMESTAMP
);

CREATE INDEX idx_subject_user       ON subjects (user_id);
CREATE INDEX idx_material_subject   ON study_materials (subject_id);
CREATE INDEX idx_summary_material   ON summaries (study_material_id);
CREATE INDEX idx_chunk_material     ON material_chunks (material_id);
CREATE INDEX idx_flashcard_subject  ON flashcards (subject_id);
CREATE INDEX idx_quiz_session_subj  ON quiz_sessions (subject_id);
CREATE INDEX idx_quiz_question_sess ON quiz_questions (session_id);
CREATE INDEX idx_attempt_question   ON quiz_attempts (question_id);
CREATE INDEX idx_chat_message_sess  ON chat_messages (session_id);