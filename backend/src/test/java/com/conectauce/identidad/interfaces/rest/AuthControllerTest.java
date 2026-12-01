package com.conectauce.identidad.interfaces.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.conectauce.identidad.application.AuthService;
import com.conectauce.identidad.application.AuthSession;
import com.conectauce.identidad.domain.IdentityErrors;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.UserRole;
import com.conectauce.identidad.infrastructure.security.JwtTokenProvider;
import com.conectauce.shared.infrastructure.config.ClockConfig;
import com.conectauce.shared.infrastructure.security.JwtConfig;
import com.conectauce.shared.infrastructure.security.SecurityConfig;
import com.conectauce.shared.infrastructure.security.SecurityErrorHandler;
import com.conectauce.shared.interfaces.rest.HealthController;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Prueba HTTP con la configuración de seguridad real; no necesita base de datos. */
@WebMvcTest({AuthController.class, HealthController.class})
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandler.class, JwtTokenProvider.class,
        ClockConfig.class})
class AuthControllerTest {

    private static final String VALID_BODY = """
            {"email":"a@uce.edu.ec","password":"secreta123"}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtTokenProvider tokenProvider;

    @MockitoBean
    private AuthService authService;

    private final UUID userId = UUID.randomUUID();
    private final AppUser user = mock(AppUser.class);

    {
        when(user.getId()).thenReturn(userId);
        when(user.getInstitutionalEmail()).thenReturn("a@uce.edu.ec");
        when(user.getFullName()).thenReturn("Usuario");
        when(user.getRole()).thenReturn(UserRole.STUDENT);
    }

    private ResultActions login(String body) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void shouldReturnTokensForValidCredentials() throws Exception {
        when(authService.login(any(), any())).thenReturn(new AuthSession("access", 900, "refresh", user));

        login(VALID_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("a@uce.edu.ec"));
    }

    @Test
    void shouldReturn401ForInvalidCredentials() throws Exception {
        when(authService.login(any(), any())).thenThrow(IdentityErrors.invalidCredentials());

        login(VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void shouldReturn403ForUnverifiedAccount() throws Exception {
        when(authService.login(any(), any())).thenThrow(IdentityErrors.accountNotVerified());

        login(VALID_BODY)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_VERIFIED"));
    }

    @Test
    void shouldReturn429WhenBlocked() throws Exception {
        when(authService.login(any(), any())).thenThrow(IdentityErrors.tooManyAttempts());

        login(VALID_BODY)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_ATTEMPTS"));
    }

    @Test
    void shouldReturn400ForNonInstitutionalEmail() throws Exception {
        login("""
                {"email":"a@gmail.com","password":"secreta123"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists());

        verifyNoInteractions(authService);
    }

    @Test
    void shouldKeepHealthPublic() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void shouldProtectOtherEndpoints() throws Exception {
        mvc.perform(get("/api/v1/publicaciones"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer falso"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAcceptIssuedAccessToken() throws Exception {
        when(authService.currentUser(userId)).thenReturn(user);

        mvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + tokenProvider.createAccessToken(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("a@uce.edu.ec"));
    }
}
