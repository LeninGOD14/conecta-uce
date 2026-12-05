package com.conectauce.moderacion.interfaces.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.UserRole;
import com.conectauce.identidad.infrastructure.security.JwtTokenProvider;
import com.conectauce.moderacion.application.ModerationOutcome;
import com.conectauce.moderacion.application.ModerationService;
import com.conectauce.moderacion.domain.ModerationErrors;
import com.conectauce.moderacion.domain.model.ContentReport;
import com.conectauce.moderacion.domain.model.ContentType;
import com.conectauce.moderacion.domain.model.ModerationAction;
import com.conectauce.moderacion.domain.model.ModerationAuditLog;
import com.conectauce.shared.infrastructure.config.ClockConfig;
import com.conectauce.shared.infrastructure.security.AuthenticatedUserProvider;
import com.conectauce.shared.infrastructure.security.JwtConfig;
import com.conectauce.shared.infrastructure.security.SecurityConfig;
import com.conectauce.shared.infrastructure.security.SecurityErrorHandler;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas HTTP y de permisos para Moderación (Issues #25 y #26, RN-04). */
@WebMvcTest(ModerationController.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandler.class, JwtTokenProvider.class,
        ClockConfig.class, AuthenticatedUserProvider.class})
class ModerationControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @MockitoBean
    private ModerationService moderationService;

    private String tokenFor(UUID userId, UserRole role) {
        AppUser actor = mock(AppUser.class);
        when(actor.getId()).thenReturn(userId);
        when(actor.getInstitutionalEmail()).thenReturn("usuario@uce.edu.ec");
        when(actor.getRole()).thenReturn(role);
        return tokenProvider.createAccessToken(actor);
    }

    @Test
    void studentCanReportContent() throws Exception {
        UUID studentId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();
        ContentReport report = new ContentReport(
                studentId, contentId, ContentType.PUBLICACION, null, "Spam comercial", Instant.now());

        when(moderationService.reportContent(eq(studentId), eq(contentId), eq(ContentType.PUBLICACION), any(), any()))
                .thenReturn(report);

        mvc.perform(post("/api/v1/moderacion/reportes")
                        .header("Authorization", "Bearer " + tokenFor(studentId, UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contentId":"%s","contentType":"PUBLICACION","reason":"Spam comercial"}"""
                                .formatted(contentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentId").value(contentId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void duplicateReportReturns409Conflict() throws Exception {
        UUID studentId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();

        when(moderationService.reportContent(any(), any(), any(), any(), any()))
                .thenThrow(ModerationErrors.duplicateReport());

        mvc.perform(post("/api/v1/moderacion/reportes")
                        .header("Authorization", "Bearer " + tokenFor(studentId, UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"contentId":"%s","contentType":"PREGUNTA","reason":"Contenido repetido"}"""
                                .formatted(contentId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_REPORT"));
    }

    @Test
    void studentCannotAccessModerationQueueOrAudit() throws Exception {
        String token = tokenFor(UUID.randomUUID(), UserRole.STUDENT);

        mvc.perform(get("/api/v1/moderacion/reportes").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(post("/api/v1/moderacion/reportes/" + UUID.randomUUID() + "/acciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"DISMISS_REPORT","reason":"Intento no autorizado"}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(get("/api/v1/moderacion/auditoria").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verifyNoInteractions(moderationService);
    }

    @Test
    void moderatorCanListPendingReportsAndApplyAction() throws Exception {
        UUID moderatorId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();
        UUID contentId = UUID.randomUUID();
        Instant now = Instant.now();

        ContentReport pending = new ContentReport(
                UUID.randomUUID(), contentId, ContentType.ARTICULO, null, "Pago externo", now);
        when(moderationService.listPendingReports(anyInt(), anyInt())).thenReturn(List.of(pending));

        String token = tokenFor(moderatorId, UserRole.MODERATOR);
        mvc.perform(get("/api/v1/moderacion/reportes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].contentType").value("ARTICULO"));

        ContentReport resolved = new ContentReport(
                UUID.randomUUID(), contentId, ContentType.ARTICULO, null, "Pago externo", now);
        resolved.resolve(moderatorId, now);
        ModerationAuditLog audit = new ModerationAuditLog(
                reportId, moderatorId, ModerationAction.DELETE_CONTENT, contentId,
                ContentType.ARTICULO, null, "Violación RN-02", now);
        when(moderationService.applyAction(eq(moderatorId), eq(reportId),
                eq(ModerationAction.DELETE_CONTENT), any(), any()))
                .thenReturn(new ModerationOutcome(resolved, audit));

        mvc.perform(post("/api/v1/moderacion/reportes/" + reportId + "/acciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"action":"DELETE_CONTENT","reason":"Violación RN-02"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report.status").value("RESOLVED"))
                .andExpect(jsonPath("$.auditLog.action").value("DELETE_CONTENT"));
    }
}
