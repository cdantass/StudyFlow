-- ==========================================
-- V5__add_option_e_to_quiz_questions.sql
-- ==========================================

ALTER TABLE quiz_questions
    ADD COLUMN IF NOT EXISTS option_e TEXT;

UPDATE quiz_questions
SET option_e = 'Alternativa não definida'
WHERE option_e IS NULL;

ALTER TABLE quiz_questions
    ALTER COLUMN option_e SET NOT NULL;