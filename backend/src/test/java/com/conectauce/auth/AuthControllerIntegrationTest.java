package com.conectauce.auth;

import com.conectauce.auth.dto.LoginRequest;
import com.conectauce.usuario.AppUser;
import com.conectauce.usuario.AppUserRepository;
import com.conectauce.usuario.AccountStatus;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private final String VALID_EMAIL = "integration@uce.edu.ec";
    private final String RAW_PASSWORD = "plainPass";

    @BeforeEach
    void setUp() {
        appUserRepository.deleteAll();
        AppUser user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setInstitutionalEmail(VALID_EMAIL);
        user.setPasswordHash(passwordEncoder.encode(RAW_PASSWORD));
        user.setAccountStatus(AccountStatus.ACTIVE);
        user.setEmailVerified(true);
        appUserRepository.save(user);
        when(jwtService.generateAccessToken(user)).thenReturn("dummy-jwt-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(3600L);
    }

    @Test
    @DisplayName("Login exitoso devuelve 200 y token")
    void loginSuccess() throws Exception {
        LoginRequest request = new LoginRequest(VALID_EMAIL, RAW_PASSWORD);
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accessToken").value("dummy-jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600));
    }

    @Test
    @DisplayName("Login con credenciales inválidas devuelve 401")
    void loginInvalidCredentials() throws Exception {
        LoginRequest request = new LoginRequest("wrong@uce.edu.ec", "any");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }
}
