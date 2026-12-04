package com.conectauce.foro.interfaces.rest;

import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.model.QuestionStatus;
import java.time.Instant;
import java.util.UUID;

/** Vista pública de una pregunta. El autor se referencia solo por {@code authorId}. */
public record ForumQuestionResponse(
        UUID id,
        UUID authorId,
        UUID categoryId,
        String title,
        String content,
        QuestionStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static ForumQuestionResponse from(ForumQuestion question) {
        return new ForumQuestionResponse(question.getId(), question.getAuthorId(), question.getCategoryId(),
                question.getTitle(), question.getContent(), question.getStatus(), question.getCreatedAt(),
                question.getUpdatedAt());
    }
}
