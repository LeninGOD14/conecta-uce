package com.conectauce.auth.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.conectauce.auth.dto.AuthResponse;
import com.conectauce.auth.dto.LoginRequest;
import com.conectauce.auth.model.RefreshToken;
import com.conectauce.auth.repository.RefreshTokenRepository;
import com.conectauce.common.error.ApiException;
import com.conectauce.config.JwtProperties;
import com.conectauce.usuario.model.AccountStatus;
import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.model.UserRole;
import com.conectauce.usuario.repository.AppUserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private static final String EMAIL = "a@uce.edu.ec";
    private static final String PASSWORD = "secreta123";
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final AppUserRepository users = mock(AppUserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final TokenService tokenService = mock(TokenService.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private AuthService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        JwtProperties properties = new JwtProperties("", Duration.ofMinutes(15), Duration.ofDays(7));
        service = new AuthService(users, refreshTokens, encoder, tokenService,
                new LoginAttemptService(clock), properties, clock);
        when(tokenService.createRefreshToken()).thenReturn("refresh");
        when(tokenService.createAccessToken(any())).thenReturn("access");
        when(tokenService.hash(any())).thenReturn("hash");
    }

    private AppUser user(AccountStatus status, boolean verified) {
        AppUser user = mock(AppUser.class);
        when(user.getId()).thenReturn(UUID.randomUUID());
        when(user.getInstitutionalEmail()).thenReturn(EMAIL);
        when(user.getPasswordHash()).thenReturn(encoder.encode(PASSWORD));
        when(user.getRole()).thenReturn(UserRole.STUDENT);
        when(user.getAccountStatus()).thenReturn(status);
        when(user.isEmailVerified()).thenReturn(verified);
        return user;
    }

    private void stored(AppUser user) {
        when(users.findByInstitutionalEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
    }

    private String loginErrorCode(String password) {
        return assertThrows(ApiException.class,
                () -> service.login(new LoginRequest(EMAIL, password))).getCode();
    }

    @Test
    void shouldIssueTokensForValidCredentials() {
        stored(user(AccountStatus.ACTIVE, true));

        AuthResponse response = service.login(new LoginRequest(EMAIL, PASSWORD));

        assertEquals("access", response.accessToken());
        assertEquals("refresh", response.refreshToken());
        verify(refreshTokens).save(any(RefreshToken.class));
    }

    @Test
    void shouldRejectUnknownEmailAndWrongPasswordTheSameWay() {
        assertEquals("INVALID_CREDENTIALS", loginErrorCode(PASSWORD));
        stored(user(AccountStatus.ACTIVE, true));
        assertEquals("INVALID_CREDENTIALS", loginErrorCode("incorrecta"));
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void shouldReportAccountStatusOnlyWithCorrectPassword() {
        stored(user(AccountStatus.PENDING, false));
        assertEquals("INVALID_CREDENTIALS", loginErrorCode("incorrecta"));
        assertEquals("ACCOUNT_NOT_VERIFIED", loginErrorCode(PASSWORD));
    }

    @Test
    void shouldRejectSuspendedAndDeletedAccounts() {
        stored(user(AccountStatus.SUSPENDED, true));
        assertEquals("ACCOUNT_SUSPENDED", loginErrorCode(PASSWORD));
        stored(user(AccountStatus.DELETED, true));
        assertEquals("INVALID_CREDENTIALS", loginErrorCode(PASSWORD));
    }

    @Test
    void shouldBlockAfterRepeatedFailures() {
        stored(user(AccountStatus.ACTIVE, true));
        for (int i = 0; i < LoginAttemptService.MAX_FAILURES; i++) {
            loginErrorCode("incorrecta");
        }
        assertEquals("TOO_MANY_ATTEMPTS", loginErrorCode(PASSWORD));
    }

    @Test
    void shouldRevokeEverySessionWhenRefreshTokenIsReused() {
        RefreshToken token = mock(RefreshToken.class);
        UUID userId = UUID.randomUUID();
        when(token.getUserId()).thenReturn(userId);
        when(token.getRevokedAt()).thenReturn(NOW.minusSeconds(60));
        when(refreshTokens.findByTokenHash("hash")).thenReturn(Optional.of(token));

        assertThrows(ApiException.class, () -> service.refresh("usado"));

        verify(refreshTokens).revokeAllByUserId(userId, NOW);
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void shouldRejectExpiredRefreshToken() {
        RefreshToken token = mock(RefreshToken.class);
        when(token.getExpiresAt()).thenReturn(NOW);
        when(refreshTokens.findByTokenHash("hash")).thenReturn(Optional.of(token));

        assertThrows(ApiException.class, () -> service.refresh("vencido"));

        verify(refreshTokens, never()).save(any());
    }
}
