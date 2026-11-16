-- ==========================================
-- V7 - Catálogo: disciplinas e assuntos
-- (a área reaproveita o enum EnemArea; não há tabela de área)
-- ==========================================

CREATE TABLE disciplines (
                             id     BIGSERIAL PRIMARY KEY,
                             name   VARCHAR(100) NOT NULL,
                             slug   VARCHAR(100) NOT NULL UNIQUE,
                             area   VARCHAR(30)  NOT NULL,
                             active BOOLEAN      NOT NULL DEFAULT TRUE,

                             CONSTRAINT ck_discipline_area CHECK (
                                 area IN ('LINGUAGENS', 'MATEMATICA', 'CIENCIAS_HUMANAS', 'CIENCIAS_NATUREZA')
                                 )
);

CREATE TABLE topics (
                        id            BIGSERIAL PRIMARY KEY,
                        discipline_id BIGINT       NOT NULL REFERENCES disciplines (id) ON DELETE RESTRICT,
                        name          VARCHAR(150) NOT NULL,
                        slug          VARCHAR(150) NOT NULL,
                        active        BOOLEAN      NOT NULL DEFAULT TRUE,

                        CONSTRAINT uq_topic_discipline_slug UNIQUE (discipline_id, slug)
);

CREATE INDEX idx_topics_discipline ON topics (discipline_id);

INSERT INTO disciplines (name, slug, area) VALUES
                                               ('Matemática',        'matematica',        'MATEMATICA'),
                                               ('Língua Portuguesa', 'lingua-portuguesa', 'LINGUAGENS'),
                                               ('Literatura',        'literatura',        'LINGUAGENS'),
                                               ('Inglês',            'ingles',            'LINGUAGENS'),
                                               ('Espanhol',          'espanhol',          'LINGUAGENS'),
                                               ('Artes',             'artes',             'LINGUAGENS'),
                                               ('História',          'historia',          'CIENCIAS_HUMANAS'),
                                               ('Geografia',         'geografia',         'CIENCIAS_HUMANAS'),
                                               ('Filosofia',         'filosofia',         'CIENCIAS_HUMANAS'),
                                               ('Sociologia',        'sociologia',        'CIENCIAS_HUMANAS'),
                                               ('Física',            'fisica',            'CIENCIAS_NATUREZA'),
                                               ('Química',           'quimica',           'CIENCIAS_NATUREZA'),
                                               ('Biologia',          'biologia',          'CIENCIAS_NATUREZA');