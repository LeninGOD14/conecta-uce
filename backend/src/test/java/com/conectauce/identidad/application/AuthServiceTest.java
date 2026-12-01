package com.conectauce.identidad.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.conectauce.identidad.application.port.PasswordHasher;
import com.conectauce.identidad.application.port.TokenProvider;
import com.conectauce.identidad.domain.model.AccountStatus;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.RefreshToken;
import com.conectauce.identidad.domain.repository.RefreshTokenRepository;
import com.conectauce.identidad.domain.repository.UserRepository;
import com.conectauce.identidad.infrastructure.security.BCryptPasswordHasher;
import com.conectauce.shared.domain.DomainException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AuthServiceTest {

    private static final String EMAIL = "a@uce.edu.ec";
    private static final String PASSWORD = "secreta123";
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final UserRepository users = mock(UserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final TokenProvider tokens = mock(TokenProvider.class);
    private final PasswordHasher hasher = new BCryptPasswordHasher(new BCryptPasswordEncoder(4));
    private AuthService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new AuthService(users, refreshTokens, hasher, tokens,
                new LoginAttemptService(clock), clock);
        when(tokens.createRefreshToken()).thenReturn("refresh");
        when(tokens.createAccessToken(any())).thenReturn("access");
        when(tokens.hash(any())).thenReturn("hash");
        when(tokens.refreshTokenTtl()).thenReturn(Duration.ofDays(7));
    }

    private void stored(AccountStatus status, boolean verified) {
        AppUser user = new AppUser(EMAIL, hasher.hash(PASSWORD), "Usuario", status, verified);
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    private String loginErrorCode(String password) {
        return assertThrows(DomainException.class, () -> service.login(EMAIL, password)).getCode();
    }

    @Test
    void shouldIssueTokensForValidCredentials() {
        stored(AccountStatus.ACTIVE, true);

        AuthSession session = service.login(EMAIL, PASSWORD);

        assertEquals("access", session.accessToken());
        assertEquals("refresh", session.refreshToken());
        verify(refreshTokens).save(any(RefreshToken.class));
    }

    @Test
    void shouldRejectUnknownEmailAndWrongPasswordTheSameWay() {
        assertEquals("INVALID_CREDENTIALS", loginErrorCode(PASSWORD));
        stored(AccountStatus.ACTIVE, true);
        assertEquals("INVALID_CREDENTIALS", loginErrorCode("incorrecta"));
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void shouldReportAccountStatusOnlyWithCorrectPassword() {
        stored(AccountStatus.PENDING, false);
        assertEquals("INVALID_CREDENTIALS", loginErrorCode("incorrecta"));
        assertEquals("ACCOUNT_NOT_VERIFIED", loginErrorCode(PASSWORD));
    }

    @Test
    void shouldRejectSuspendedAndDeletedAccounts() {
        stored(AccountStatus.SUSPENDED, true);
        assertEquals("ACCOUNT_SUSPENDED", loginErrorCode(PASSWORD));
        stored(AccountStatus.DELETED, true);
        assertEquals("INVALID_CREDENTIALS", loginErrorCode(PASSWORD));
    }

    @Test
    void shouldBlockAfterRepeatedFailures() {
        stored(AccountStatus.ACTIVE, true);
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
        when(token.isRevoked()).thenReturn(true);
        when(refreshTokens.findByTokenHash("hash")).thenReturn(Optional.of(token));

        assertThrows(DomainException.class, () -> service.refresh("usado"));

        verify(refreshTokens).revokeAllByUserId(userId, NOW);
        verify(refreshTokens, never()).save(any());
    }

    @Test
    void shouldRejectExpiredRefreshToken() {
        RefreshToken token = RefreshToken.issue(UUID.randomUUID(), "hash", NOW.minus(Duration.ofDays(7)),
                Duration.ofDays(7));
        when(refreshTokens.findByTokenHash("hash")).thenReturn(Optional.of(token));

        assertThrows(DomainException.class, () -> service.refresh("vencido"));

        verify(refreshTokens, never()).save(any());
    }
}
