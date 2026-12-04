package com.conectauce.foro.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Filtros combinables del listado de preguntas (HU06). Todos los campos son opcionales. */
public record ForumQuestionFilter(UUID categoryId, QuestionStatus status, String text, Instant createdFrom,
        Instant createdTo) {

    public static ForumQuestionFilter vacio() {
        return new ForumQuestionFilter(null, null, null, null, null);
    }
}
