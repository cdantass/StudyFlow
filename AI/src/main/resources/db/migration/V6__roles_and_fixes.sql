-- Perfis de usuário
ALTER TABLE users
    ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'STUDENT';

ALTER TABLE users
    ADD CONSTRAINT ck_users_role CHECK (role IN ('STUDENT', 'ADMIN'));

-- Corrige o CHECK da V2: a V5 adicionou a alternativa E, mas a constraint só aceitava A-D
ALTER TABLE quiz_questions
DROP CONSTRAINT IF EXISTS ck_correct_answer;

ALTER TABLE quiz_questions
    ADD CONSTRAINT ck_correct_answer CHECK (correct_answer IN ('A', 'B', 'C', 'D', 'E'));