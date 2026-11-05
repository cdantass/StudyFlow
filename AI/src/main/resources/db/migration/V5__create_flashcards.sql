CREATE TABLE flashcards (

                            id BIGSERIAL PRIMARY KEY,

                            subject_id BIGINT NOT NULL,

                            question TEXT NOT NULL,

                            answer TEXT NOT NULL,

                            CONSTRAINT fk_flashcard_subject
                                FOREIGN KEY(subject_id)
                                    REFERENCES subjects(id)
                                    ON DELETE CASCADE
);