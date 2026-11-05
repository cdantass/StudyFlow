CREATE TABLE study_profiles (

                                id BIGSERIAL PRIMARY KEY,

                                user_id BIGINT UNIQUE NOT NULL,

                                total_questions INTEGER DEFAULT 0,

                                total_correct_answers INTEGER DEFAULT 0,

                                overall_accuracy DOUBLE PRECISION DEFAULT 0,

                                strongest_topic VARCHAR(255),

                                weakest_topic VARCHAR(255),

                                CONSTRAINT fk_profile_user
                                    FOREIGN KEY(user_id)
                                        REFERENCES users(id)
);