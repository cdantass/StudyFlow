CREATE TABLE tutor_sessions (

                                id BIGSERIAL PRIMARY KEY,

                                user_id BIGINT NOT NULL,

                                subject_id BIGINT NOT NULL,

                                mode VARCHAR(50),

                                state VARCHAR(100),

                                difficulty VARCHAR(20),

                                quantity INTEGER,

                                CONSTRAINT fk_tutor_user
                                    FOREIGN KEY(user_id)
                                        REFERENCES users(id),

                                CONSTRAINT fk_tutor_subject
                                    FOREIGN KEY(subject_id)
                                        REFERENCES subjects(id)
);