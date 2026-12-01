package com.conectauce.identidad.application;

import com.conectauce.identidad.application.port.PasswordHasher;
import com.conectauce.identidad.application.port.TokenProvider;
import com.conectauce.identidad.domain.IdentityErrors;
import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.RefreshToken;
import com.conectauce.identidad.domain.repository.RefreshTokenRepository;
import com.conectauce.identidad.domain.repository.UserRepository;
import com.conectauce.shared.domain.DomainException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Casos de uso de autenticación: login, refresh, logout y usuario actual. */
@Service
public class AuthService {

    /** BCrypt solo procesa 72 bytes. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordHasher passwordHasher;
    private final TokenProvider tokens;
    private final LoginAttemptService loginAttempts;
    private final Clock clock;
    /** Se compara cuando el correo no existe, para que el tiempo de respuesta no lo delate. */
    private final String dummyHash;

    public AuthService(UserRepository users, RefreshTokenRepository refreshTokens,
            PasswordHasher passwordHasher, TokenProvider tokens,
            LoginAttemptService loginAttempts, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordHasher = passwordHasher;
        this.tokens = tokens;
        this.loginAttempts = loginAttempts;
        this.clock = clock;
        this.dummyHash = passwordHasher.hash(UUID.randomUUID().toString());
    }

    /** @param email correo ya normalizado (minúsculas, sin espacios). */
    public AuthSession login(String email, String password) {
        if (loginAttempts.isBlocked(email)) {
            throw IdentityErrors.tooManyAttempts();
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            loginAttempts.recordFailure(email);
            throw IdentityErrors.invalidCredentials();
        }

        AppUser user = users.findByEmail(email).orElse(null);
        String storedHash = user == null ? dummyHash : user.getPasswordHash();
        boolean passwordMatches = passwordHasher.matches(password, storedHash);

        if (user == null || !passwordMatches || user.isDeleted()) {
            loginAttempts.recordFailure(email);
            throw IdentityErrors.invalidCredentials();
        }
        // El estado de la cuenta solo se revela a quien ya demostró conocer la contraseña.
        user.assertCanSignIn();
        loginAttempts.reset(email);
        return openSession(user);
    }

    /** Rota el refresh token. Reutilizar uno ya usado cierra todas las sesiones del usuario. */
    @Transactional(noRollbackFor = DomainException.class)
    public AuthSession refresh(String rawToken) {
        Instant now = clock.instant();
        RefreshToken token = refreshTokens.findByTokenHash(tokens.hash(rawToken))
                .orElseThrow(IdentityErrors::invalidRefreshToken);

        if (token.isRevoked()) {
            refreshTokens.revokeAllByUserId(token.getUserId(), now);
            throw IdentityErrors.invalidRefreshToken();
        }
        if (token.isExpiredAt(now)) {
            throw IdentityErrors.invalidRefreshToken();
        }
        AppUser user = users.findById(token.getUserId())
                .filter(found -> !found.isDeleted())
                .orElseThrow(IdentityErrors::invalidRefreshToken);
        user.assertCanSignIn();

        if (refreshTokens.revoke(token.getId(), now) == 0) {
            // Otra petición lo usó al mismo tiempo.
            refreshTokens.revokeAllByUserId(token.getUserId(), now);
            throw IdentityErrors.invalidRefreshToken();
        }
        return openSession(user);
    }

    /** Idempotente: un token desconocido o ya revocado no produce error. */
    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(tokens.hash(rawToken))
                .ifPresent(token -> refreshTokens.revoke(token.getId(), clock.instant()));
    }

    public AppUser currentUser(UUID userId) {
        AppUser user = users.findById(userId)
                .filter(found -> !found.isDeleted())
                .orElseThrow(IdentityErrors::sessionNoLongerValid);
        user.assertCanSignIn();
        return user;
    }

    private AuthSession openSession(AppUser user) {
        String refreshToken = tokens.createRefreshToken();
        refreshTokens.save(RefreshToken.issue(user.getId(), tokens.hash(refreshToken),
                clock.instant(), tokens.refreshTokenTtl()));
        return new AuthSession(tokens.createAccessToken(user), tokens.accessTokenTtlSeconds(),
                refreshToken, user);
    }
}
