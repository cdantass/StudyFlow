CREATE TABLE quiz_attempts (

                               id BIGSERIAL PRIMARY KEY,

                               question_id BIGINT NOT NULL,

                               user_answer VARCHAR(10),

                               correct BOOLEAN NOT NULL,

                               answered_at TIMESTAMP NOT NULL,

                               CONSTRAINT fk_attempt_question
                                   FOREIGN KEY(question_id)
                                       REFERENCES quiz_questions(id)
);
