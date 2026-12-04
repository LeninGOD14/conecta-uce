package com.conectauce.foro.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.conectauce.foro.domain.model.ForumCategory;
import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.model.ForumQuestionFilter;
import com.conectauce.foro.domain.repository.ForumCategoryRepository;
import com.conectauce.foro.domain.repository.ForumQuestionRepository;
import com.conectauce.shared.domain.DomainException;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.domain.PageRequest;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ForumServiceTest {

    private final ForumCategoryRepository categories = mock(ForumCategoryRepository.class);
    private final ForumQuestionRepository questions = mock(ForumQuestionRepository.class);
    private ForumService service;

    private final UUID authorId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private final ForumCategory category = mock(ForumCategory.class);

    @BeforeEach
    void setUp() {
        service = new ForumService(categories, questions);
        when(categories.findById(categoryId)).thenReturn(Optional.of(category));
        when(questions.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldRejectCreatingQuestionWithUnknownCategory() {
        UUID unknownCategoryId = UUID.randomUUID();
        when(categories.findById(unknownCategoryId)).thenReturn(Optional.empty());

        DomainException error = assertThrows(DomainException.class,
                () -> service.createQuestion(authorId, unknownCategoryId, "título", "contenido"));

        assertEquals("CATEGORY_NOT_FOUND", error.getCode());
    }

    @Test
    void shouldCreateQuestionWhenCategoryExists() {
        ForumQuestion created = service.createQuestion(authorId, categoryId, "título", "contenido");

        assertEquals(authorId, created.getAuthorId());
        assertEquals(categoryId, created.getCategoryId());
    }

    @Test
    void shouldRejectUpdateFromSomeoneElse() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");
        UUID questionId = UUID.randomUUID();
        when(questions.findById(questionId)).thenReturn(Optional.of(question));

        DomainException error = assertThrows(DomainException.class,
                () -> service.updateQuestion(questionId, UUID.randomUUID(), categoryId, "otro", "otro"));

        assertEquals("NOT_QUESTION_AUTHOR", error.getCode());
    }

    @Test
    void shouldRejectDeleteFromSomeoneElse() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");
        UUID questionId = UUID.randomUUID();
        when(questions.findById(questionId)).thenReturn(Optional.of(question));

        assertThrows(DomainException.class, () -> service.deleteQuestion(questionId, UUID.randomUUID()));
        verify(questions, never()).deleteById(any());
    }

    @Test
    void shouldDeleteOwnQuestion() {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");
        UUID questionId = UUID.randomUUID();
        when(questions.findById(questionId)).thenReturn(Optional.of(question));

        service.deleteQuestion(questionId, authorId);

        verify(questions).deleteById(questionId);
    }

    @Test
    void shouldFailWhenQuestionDoesNotExist() {
        UUID questionId = UUID.randomUUID();
        when(questions.findById(questionId)).thenReturn(Optional.empty());

        DomainException error = assertThrows(DomainException.class, () -> service.getQuestion(questionId));

        assertEquals("QUESTION_NOT_FOUND", error.getCode());
    }

    @Test
    void shouldDelegateListingToRepository() {
        PageRequest pageRequest = PageRequest.of(0, 10, null, Set.of());
        ForumQuestionFilter filter = new ForumQuestionFilter(categoryId, null, null, null, null);
        Page<ForumQuestion> expected = new Page<>(java.util.List.of(), 0, 10, 0, 0);
        when(questions.search(filter, pageRequest)).thenReturn(expected);

        Page<ForumQuestion> result = service.listQuestions(filter, pageRequest);

        assertEquals(expected, result);
    }
}
