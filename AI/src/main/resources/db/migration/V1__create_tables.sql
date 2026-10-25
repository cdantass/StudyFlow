-- =====================================================
-- STUDYFLOW AI - V1
-- PostgreSQL
-- =====================================================

DROP TABLE IF EXISTS summaries CASCADE;
DROP TABLE IF EXISTS study_materials CASCADE;
DROP TABLE IF EXISTS subjects CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- =====================================================
-- USERS
-- =====================================================

CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,

                       name VARCHAR(255) NOT NULL,

                       email VARCHAR(255) NOT NULL UNIQUE
);

-- =====================================================
-- SUBJECTS
-- =====================================================

CREATE TABLE subjects (
                          id BIGSERIAL PRIMARY KEY,

                          user_id BIGINT NOT NULL,

                          title VARCHAR(255) NOT NULL,

                          CONSTRAINT fk_subject_user
                              FOREIGN KEY (user_id)
                                  REFERENCES users(id)
                                  ON DELETE CASCADE
);

-- =====================================================
-- STUDY MATERIALS
-- =====================================================

CREATE TABLE study_materials (

                                 id BIGSERIAL PRIMARY KEY,

                                 subject_id BIGINT NOT NULL,

                                 file_name VARCHAR(255) NOT NULL,

                                 file_path TEXT NOT NULL,

                                 content_type VARCHAR(255) NOT NULL,

                                 upload_date TIMESTAMP NOT NULL,

                                 extracted_text TEXT,

                                 CONSTRAINT fk_material_subject
                                     FOREIGN KEY (subject_id)
                                         REFERENCES subjects(id)
                                         ON DELETE CASCADE
);

-- =====================================================
-- SUMMARIES
-- =====================================================

CREATE TABLE summaries (

                           id BIGSERIAL PRIMARY KEY,

                           study_material_id BIGINT NOT NULL,

                           content TEXT NOT NULL,

                           created_at TIMESTAMP NOT NULL,

                           CONSTRAINT fk_summary_material
                               FOREIGN KEY (study_material_id)
                                   REFERENCES study_materials(id)
                                   ON DELETE CASCADE
);

-- =====================================================
-- INDEXES
-- =====================================================

CREATE INDEX idx_subject_user
    ON subjects(user_id);

CREATE INDEX idx_material_subject
    ON study_materials(subject_id);

CREATE INDEX idx_summary_material
    ON summaries(study_material_id);