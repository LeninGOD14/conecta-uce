package com.conectauce.identidad.interfaces.rest;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.conectauce.identidad.application.UserRoleService;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.UserRole;
import com.conectauce.identidad.infrastructure.security.JwtTokenProvider;
import com.conectauce.shared.infrastructure.config.ClockConfig;
import com.conectauce.shared.infrastructure.security.AuthenticatedUserProvider;
import com.conectauce.shared.infrastructure.security.JwtConfig;
import com.conectauce.shared.infrastructure.security.SecurityConfig;
import com.conectauce.shared.infrastructure.security.SecurityErrorHandler;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Prueba de autorización por rol en endpoints administrativos (Issue #17, RN-04). */
@WebMvcTest(UserAdminController.class)
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandler.class, JwtTokenProvider.class,
        ClockConfig.class, AuthenticatedUserProvider.class})
class UserAdminControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @MockitoBean
    private UserRoleService userRoleService;

    private String tokenFor(UserRole role) {
        AppUser actor = mock(AppUser.class);
        when(actor.getId()).thenReturn(UUID.randomUUID());
        when(actor.getInstitutionalEmail()).thenReturn("actor@uce.edu.ec");
        when(actor.getRole()).thenReturn(role);
        return tokenProvider.createAccessToken(actor);
    }

    @Test
    void adminCanChangeUserRole() throws Exception {
        UUID targetId = UUID.randomUUID();
        AppUser updated = mock(AppUser.class);
        when(updated.getId()).thenReturn(targetId);
        when(updated.getInstitutionalEmail()).thenReturn("estudiante@uce.edu.ec");
        when(updated.getFullName()).thenReturn("Estudiante UCE");
        when(updated.getRole()).thenReturn(UserRole.MODERATOR);
        when(userRoleService.changeRole(eq(targetId), eq(UserRole.MODERATOR))).thenReturn(updated);

        mvc.perform(patch("/api/v1/admin/users/" + targetId + "/role")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"MODERATOR"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(targetId.toString()))
                .andExpect(jsonPath("$.role").value("MODERATOR"));
    }

    @Test
    void studentReceives403ApiErrorWhenChangingRole() throws Exception {
        UUID targetId = UUID.randomUUID();

        mvc.perform(patch("/api/v1/admin/users/" + targetId + "/role")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN"}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.path").value("/api/v1/admin/users/" + targetId + "/role"));

        verifyNoInteractions(userRoleService);
    }

    @Test
    void moderatorReceives403ApiErrorWhenChangingRole() throws Exception {
        UUID targetId = UUID.randomUUID();

        mvc.perform(patch("/api/v1/admin/users/" + targetId + "/role")
                        .header("Authorization", "Bearer " + tokenFor(UserRole.MODERATOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN"}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verifyNoInteractions(userRoleService);
    }

    @Test
    void unauthenticatedReceives401ApiError() throws Exception {
        UUID targetId = UUID.randomUUID();

        mvc.perform(patch("/api/v1/admin/users/" + targetId + "/role")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"role":"ADMIN"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(userRoleService);
    }
}
