CREATE TABLE material_chunks (

                                 id BIGSERIAL PRIMARY KEY,

                                 material_id BIGINT NOT NULL,

                                 chunk_index INTEGER NOT NULL,

                                 content TEXT NOT NULL,

                                 CONSTRAINT fk_chunk_material
                                     FOREIGN KEY(material_id)
                                         REFERENCES study_materials(id)
);