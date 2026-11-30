package com.conectauce.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.conectauce.auth.dto.AuthResponse;
import com.conectauce.auth.dto.UserResponse;
import com.conectauce.auth.service.AuthService;
import com.conectauce.auth.service.TokenService;
import com.conectauce.common.error.ApiException;
import com.conectauce.common.health.HealthController;
import com.conectauce.config.JwtConfig;
import com.conectauce.config.SecurityConfig;
import com.conectauce.config.SecurityErrorHandler;
import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.model.UserRole;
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
@Import({SecurityConfig.class, JwtConfig.class, SecurityErrorHandler.class, TokenService.class})
class AuthControllerTest {

    private static final String VALID_BODY = """
            {"email":"a@uce.edu.ec","password":"secreta123"}""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private AuthService authService;

    private final UserResponse profile = new UserResponse(UUID.randomUUID(), "a@uce.edu.ec",
            "Usuario", UserRole.STUDENT, null, null, null);

    private ResultActions login(String body) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void shouldReturnTokensForValidCredentials() throws Exception {
        when(authService.login(any()))
                .thenReturn(new AuthResponse("access", "Bearer", 900, "refresh", profile));

        login(VALID_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access"))
                .andExpect(jsonPath("$.user.email").value("a@uce.edu.ec"));
    }

    @Test
    void shouldReturn401ForInvalidCredentials() throws Exception {
        when(authService.login(any())).thenThrow(ApiException.invalidCredentials());

        login(VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void shouldReturn403ForUnverifiedAccount() throws Exception {
        when(authService.login(any())).thenThrow(ApiException.accountNotVerified());

        login(VALID_BODY)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_VERIFIED"));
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
        mvc.perform(get("/api/v1/health")).andExpect(status().isOk());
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
        AppUser user = mock(AppUser.class);
        when(user.getId()).thenReturn(profile.id());
        when(user.getInstitutionalEmail()).thenReturn(profile.email());
        when(user.getRole()).thenReturn(UserRole.STUDENT);
        when(authService.currentUser(profile.id())).thenReturn(profile);

        mvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + tokenService.createAccessToken(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("a@uce.edu.ec"));
    }
}
