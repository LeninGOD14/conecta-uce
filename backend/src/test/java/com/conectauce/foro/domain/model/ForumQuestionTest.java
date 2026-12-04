package com.conectauce.foro.domain.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.conectauce.shared.domain.DomainException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ForumQuestionTest {

    private final UUID authorId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    @Test
    void shouldRejectPublishingWithoutCategory() {
        DomainException error = assertThrows(DomainException.class,
                () -> ForumQuestion.publicar(authorId, null, "título", "contenido"));

        assertEquals("CATEGORY_REQUIRED", error.getCode());
    }

    @Test
    void shouldStartOpenWhenPublished() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");

        assertEquals(QuestionStatus.OPEN, question.getStatus());
        assertEquals(authorId, question.getAuthorId());
        assertEquals(categoryId, question.getCategoryId());
    }

    @Test
    void shouldAllowOnlyAuthorToModify() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");

        assertDoesNotThrow(() -> question.assertOwnedBy(authorId));
        DomainException error = assertThrows(DomainException.class,
                () -> question.assertOwnedBy(UUID.randomUUID()));
        assertEquals("NOT_QUESTION_AUTHOR", error.getCode());
    }

    @Test
    void shouldRejectEditingWithoutCategory() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");

        DomainException error = assertThrows(DomainException.class,
                () -> question.editar(null, "otro título", "otro contenido"));
        assertEquals("CATEGORY_REQUIRED", error.getCode());
    }

    @Test
    void shouldUpdateFieldsWhenEdited() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");
        UUID newCategoryId = UUID.randomUUID();

        question.editar(newCategoryId, "nuevo título", "nuevo contenido");

        assertEquals(newCategoryId, question.getCategoryId());
        assertEquals("nuevo título", question.getTitle());
        assertEquals("nuevo contenido", question.getContent());
    }
}
