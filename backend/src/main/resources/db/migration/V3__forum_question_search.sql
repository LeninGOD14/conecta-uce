-- Búsqueda por texto (HU06): índice de texto completo sobre título y contenido de las preguntas.

ALTER TABLE forum_question
    ADD COLUMN search_vector tsvector
    GENERATED ALWAYS AS (to_tsvector('spanish', title || ' ' || content)) STORED;

CREATE INDEX idx_forum_question_search_vector ON forum_question USING GIN (search_vector);
