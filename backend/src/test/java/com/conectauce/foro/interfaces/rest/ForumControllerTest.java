package com.conectauce.foro.interfaces.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.conectauce.foro.application.ForumService;
import com.conectauce.foro.domain.ForoErrors;
import com.conectauce.foro.domain.model.ForumQuestion;
import com.conectauce.foro.domain.model.ForumQuestionFilter;
import com.conectauce.foro.domain.model.QuestionStatus;
import com.conectauce.shared.domain.Page;
import com.conectauce.shared.infrastructure.config.ClockConfig;
import com.conectauce.shared.infrastructure.security.JwtConfig;
import com.conectauce.shared.infrastructure.security.SecurityConfig;
import com.conectauce.shared.infrastructure.security.SecurityErrorHandler;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba HTTP con la configuración de seguridad real; no necesita base de datos. */
@WebMvcTest(ForumController.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandler.class, ClockConfig.class})
class ForumControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ForumService forumService;

    private final UUID authorId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();
    private final UUID questionId = UUID.randomUUID();

    private static final String VALID_BODY = """
            {"categoryId":"%s","title":"¿Cómo me inscribo?","content":"No encuentro el formulario"}""";

    @Test
    void shouldRequireAuthenticationToCreateQuestion() throws Exception {
        mvc.perform(post("/api/v1/foro/preguntas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.formatted(categoryId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectCreatingQuestionWithoutCategory() throws Exception {
        mvc.perform(post("/api/v1/foro/preguntas")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":null,"title":"título","content":"contenido"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.categoryId").exists());
    }

    @Test
    void shouldCreateQuestionForAuthenticatedUser() throws Exception {
        ForumQuestion created = ForumQuestion.publicar(authorId, categoryId, "¿Cómo me inscribo?",
                "No encuentro el formulario");
        when(forumService.createQuestion(eq(authorId), eq(categoryId), any(), any())).thenReturn(created);

        mvc.perform(post("/api/v1/foro/preguntas")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorId").value(authorId.toString()))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void shouldReturn404WhenCategoryDoesNotExist() throws Exception {
        when(forumService.createQuestion(eq(authorId), eq(categoryId), any(), any()))
                .thenThrow(ForoErrors.categoryNotFound());

        mvc.perform(post("/api/v1/foro/preguntas")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.formatted(categoryId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
    }

    @Test
    void shouldReturn403WhenEditingSomeoneElsesQuestion() throws Exception {
        when(forumService.updateQuestion(eq(questionId), eq(authorId), eq(categoryId), any(), any()))
                .thenThrow(ForoErrors.notQuestionAuthor());

        mvc.perform(put("/api/v1/foro/preguntas/{id}", questionId)
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY.formatted(categoryId)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_QUESTION_AUTHOR"));
    }

    @Test
    void shouldDeleteOwnQuestion() throws Exception {
        mvc.perform(delete("/api/v1/foro/preguntas/{id}", questionId)
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString()))))
                .andExpect(status().isNoContent());

        verify(forumService).deleteQuestion(questionId, authorId);
    }

    @Test
    void shouldListCategoriesWithoutAuthentication() throws Exception {
        when(forumService.listCategories()).thenReturn(List.of());

        mvc.perform(get("/api/v1/foro/categorias")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString()))))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectInvalidSortField() throws Exception {
        mvc.perform(get("/api/v1/foro/preguntas")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .param("sort", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SORT_FIELD"));
    }

    @Test
    void shouldListQuestionsPaginated() throws Exception {
        ForumQuestion question = ForumQuestion.publicar(authorId, categoryId, "título", "contenido");
        when(forumService.listQuestions(any(), any()))
                .thenReturn(new Page<>(List.of(question), 0, 20, 1, 1));

        mvc.perform(get("/api/v1/foro/preguntas")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .param("categoryId", categoryId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].title").value("título"))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void shouldCombineSearchAndFilters() throws Exception {
        when(forumService.listQuestions(any(), any())).thenReturn(new Page<>(List.of(), 0, 20, 0, 0));

        mvc.perform(get("/api/v1/foro/preguntas")
                        .with(jwt().jwt(jwt -> jwt.subject(authorId.toString())))
                        .param("q", "inscripción")
                        .param("status", "OPEN")
                        .param("from", "2026-01-01T00:00:00Z")
                        .param("to", "2026-12-31T23:59:59Z"))
                .andExpect(status().isOk());

        ArgumentCaptor<ForumQuestionFilter> captor = ArgumentCaptor.forClass(ForumQuestionFilter.class);
        verify(forumService).listQuestions(captor.capture(), any());
        ForumQuestionFilter filter = captor.getValue();
        assertEquals("inscripción", filter.text());
        assertEquals(QuestionStatus.OPEN, filter.status());
    }
}
