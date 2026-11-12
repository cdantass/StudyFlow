-- ==========================================
-- StudyFlow AI
-- V3__security_and_integrity.sql
-- ==========================================

-- ==========================================
-- USERS
-- ==========================================

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email_lower
    ON users (LOWER(email));

-- ==========================================
-- STUDY PROFILES
-- ==========================================

ALTER TABLE study_profiles
    ADD COLUMN IF NOT EXISTS subject_id BIGINT;

ALTER TABLE study_profiles
    ADD CONSTRAINT fk_study_profile_subject
        FOREIGN KEY (subject_id)
            REFERENCES subjects(id)
            ON DELETE CASCADE;

ALTER TABLE study_profiles
DROP CONSTRAINT IF EXISTS study_profiles_user_id_key;

ALTER TABLE study_profiles
    ADD CONSTRAINT uq_study_profile_user_subject
        UNIQUE (user_id, subject_id);

-- ==========================================
-- FLASHCARDS
-- ==========================================

ALTER TABLE flashcards
    ALTER COLUMN question SET NOT NULL;

ALTER TABLE flashcards
    ALTER COLUMN answer SET NOT NULL;

-- ==========================================
-- SUMMARIES
-- ==========================================

ALTER TABLE summaries
    ALTER COLUMN content SET NOT NULL;

-- ==========================================
-- CHAT
-- ==========================================

ALTER TABLE chat_messages
    ALTER COLUMN role SET NOT NULL;

ALTER TABLE chat_messages
    ALTER COLUMN content SET NOT NULL;

ALTER TABLE chat_messages
    ALTER COLUMN created_at SET NOT NULL;

ALTER TABLE chat_sessions
    ALTER COLUMN subject_id SET NOT NULL;

ALTER TABLE chat_sessions
    ALTER COLUMN created_at SET NOT NULL;

-- ==========================================
-- QUIZ QUESTIONS
-- ==========================================

ALTER TABLE quiz_questions
    ALTER COLUMN topic SET NOT NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN question SET NOT NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN option_a SET NOT NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN option_b SET NOT NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN option_c SET NOT NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN option_d SET NOT NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN correct_answer SET NOT NULL;

-- ==========================================
-- QUIZ ATTEMPTS
-- ==========================================

ALTER TABLE quiz_attempts
    ALTER COLUMN user_answer SET NOT NULL;

ALTER TABLE quiz_attempts
    ALTER COLUMN explanation SET DEFAULT NULL;

-- ==========================================
-- QUIZ SESSIONS
-- ==========================================

ALTER TABLE quiz_sessions
    ALTER COLUMN subject_id SET NOT NULL;

ALTER TABLE quiz_sessions
    ALTER COLUMN difficulty SET NOT NULL;

ALTER TABLE quiz_sessions
    ALTER COLUMN total_questions SET NOT NULL;

ALTER TABLE quiz_sessions
    ALTER COLUMN created_at SET NOT NULL;

-- ==========================================
-- STUDY MATERIALS
-- ==========================================

ALTER TABLE study_materials
    ALTER COLUMN file_name SET NOT NULL;

ALTER TABLE study_materials
    ALTER COLUMN file_path SET NOT NULL;

ALTER TABLE study_materials
    ALTER COLUMN content_type SET NOT NULL;

ALTER TABLE study_materials
    ALTER COLUMN upload_date SET NOT NULL;

-- ==========================================
-- MATERIAL CHUNKS
-- ==========================================

ALTER TABLE material_chunks
    ALTER COLUMN content SET NOT NULL;

ALTER TABLE material_chunks
    ALTER COLUMN chunk_index SET NOT NULL;

-- ==========================================
-- PERFORMANCE INDEXES
-- ==========================================

CREATE INDEX IF NOT EXISTS idx_quiz_session_subject
    ON quiz_sessions(subject_id);

CREATE INDEX IF NOT EXISTS idx_material_subject
    ON study_materials(subject_id);

CREATE INDEX IF NOT EXISTS idx_chunk_material
    ON material_chunks(material_id);

CREATE INDEX IF NOT EXISTS idx_flashcard_subject
    ON flashcards(subject_id);

CREATE INDEX IF NOT EXISTS idx_summary_material
    ON summaries(study_material_id);

CREATE INDEX IF NOT EXISTS idx_profile_subject
    ON study_profiles(subject_id);