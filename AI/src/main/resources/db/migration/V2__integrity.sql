-- V2__integrity.sql
ALTER TABLE quiz_attempts ADD CONSTRAINT uq_attempt_question UNIQUE (question_id);
ALTER TABLE quiz_attempts ADD COLUMN explanation TEXT;
ALTER TABLE quiz_questions ADD CONSTRAINT ck_correct_answer CHECK (correct_answer IN ('A','B','C','D'));
ALTER TABLE chat_messages ADD CONSTRAINT ck_role CHECK (role IN ('USER','ASSISTANT'));
CREATE INDEX idx_chat_session_subject ON chat_sessions (subject_id);