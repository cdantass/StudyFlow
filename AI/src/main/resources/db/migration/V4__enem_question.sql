CREATE TABLE enem_questions (
                                id BIGSERIAL PRIMARY KEY,

                                year INTEGER NOT NULL,

                                area VARCHAR(50) NOT NULL,

                                topic VARCHAR(255) NOT NULL,

                                difficulty VARCHAR(20) NOT NULL,

                                statement TEXT NOT NULL,

                                supporting_text TEXT,

                                image_url TEXT,

                                option_a TEXT NOT NULL,

                                option_b TEXT NOT NULL,

                                option_c TEXT NOT NULL,

                                option_d TEXT NOT NULL,

                                option_e TEXT NOT NULL,

                                correct_answer VARCHAR(1) NOT NULL,

                                official_explanation TEXT,

                                source VARCHAR(255) NOT NULL,

                                active BOOLEAN NOT NULL DEFAULT TRUE,

                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                CONSTRAINT ck_enem_question_area
                                    CHECK (
                                        area IN (
                                                 'LINGUAGENS',
                                                 'MATEMATICA',
                                                 'CIENCIAS_HUMANAS',
                                                 'CIENCIAS_NATUREZA'
                                            )
                                        ),

                                CONSTRAINT ck_enem_question_difficulty
                                    CHECK (
                                        difficulty IN (
                                                       'EASY',
                                                       'MEDIUM',
                                                       'HARD'
                                            )
                                        ),

                                CONSTRAINT ck_enem_correct_answer
                                    CHECK (
                                        correct_answer IN (
                                                           'A',
                                                           'B',
                                                           'C',
                                                           'D',
                                                           'E'
                                            )
                                        )
);

CREATE TABLE enem_question_attempts (
                                        id BIGSERIAL PRIMARY KEY,

                                        user_id BIGINT NOT NULL,

                                        question_id BIGINT NOT NULL,

                                        user_answer VARCHAR(1) NOT NULL,

                                        correct BOOLEAN NOT NULL,

                                        explanation TEXT,

                                        answered_at TIMESTAMP NOT NULL,

                                        CONSTRAINT fk_enem_attempt_user
                                            FOREIGN KEY (user_id)
                                                REFERENCES users(id)
                                                ON DELETE CASCADE,

                                        CONSTRAINT fk_enem_attempt_question
                                            FOREIGN KEY (question_id)
                                                REFERENCES enem_questions(id)
                                                ON DELETE CASCADE,

                                        CONSTRAINT ck_enem_user_answer
                                            CHECK (
                                                user_answer IN (
                                                                'A',
                                                                'B',
                                                                'C',
                                                                'D',
                                                                'E'
                                                    )
                                                )
);

CREATE INDEX idx_enem_question_filters
    ON enem_questions (
                       area,
                       year,
                       topic,
                       difficulty
        );

CREATE INDEX idx_enem_attempt_user
    ON enem_question_attempts(user_id);

CREATE INDEX idx_enem_attempt_question
    ON enem_question_attempts(question_id);

CREATE INDEX idx_enem_attempt_user_answered
    ON enem_question_attempts(
                              user_id,
                              answered_at DESC
        );