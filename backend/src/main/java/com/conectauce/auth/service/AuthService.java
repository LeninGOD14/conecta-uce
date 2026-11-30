package com.conectauce.auth.service;

import com.conectauce.auth.dto.AuthResponse;
import com.conectauce.auth.dto.LoginRequest;
import com.conectauce.auth.dto.UserResponse;
import com.conectauce.auth.model.RefreshToken;
import com.conectauce.auth.repository.RefreshTokenRepository;
import com.conectauce.common.error.ApiException;
import com.conectauce.config.JwtProperties;
import com.conectauce.usuario.model.AccountStatus;
import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.repository.AppUserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** BCrypt solo procesa 72 bytes. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LoginAttemptService loginAttempts;
    private final JwtProperties properties;
    private final Clock clock;
    /** Se compara cuando el correo no existe, para que el tiempo de respuesta no lo delate. */
    private final String dummyHash;

    public AuthService(AppUserRepository users, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, TokenService tokenService,
            LoginAttemptService loginAttempts, JwtProperties properties, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.loginAttempts = loginAttempts;
        this.properties = properties;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email();
        if (loginAttempts.isBlocked(email)) {
            throw ApiException.tooManyAttempts();
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            loginAttempts.recordFailure(email);
            throw ApiException.invalidCredentials();
        }

        AppUser user = users.findByInstitutionalEmailIgnoreCase(email).orElse(null);
        String storedHash = user == null ? dummyHash : user.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(request.password(), storedHash);

        if (user == null || !passwordMatches || user.getAccountStatus() == AccountStatus.DELETED) {
            loginAttempts.recordFailure(email);
            throw ApiException.invalidCredentials();
        }
        // El estado de la cuenta solo se revela a quien ya demostró conocer la contraseña.
        ensureCanSignIn(user);
        loginAttempts.reset(email);
        return issueTokens(user);
    }

    /** Rota el refresh token. Reutilizar uno ya usado cierra todas las sesiones del usuario. */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(String rawToken) {
        Instant now = clock.instant();
        RefreshToken token = refreshTokens.findByTokenHash(tokenService.hash(rawToken))
                .orElseThrow(ApiException::invalidRefreshToken);

        if (token.getRevokedAt() != null) {
            refreshTokens.revokeAllByUserId(token.getUserId(), now);
            throw ApiException.invalidRefreshToken();
        }
        if (!token.getExpiresAt().isAfter(now)) {
            throw ApiException.invalidRefreshToken();
        }
        AppUser user = users.findById(token.getUserId())
                .orElseThrow(ApiException::invalidRefreshToken);
        ensureCanSignIn(user);

        if (refreshTokens.revoke(token.getId(), now) == 0) {
            // Otra petición lo usó al mismo tiempo.
            refreshTokens.revokeAllByUserId(token.getUserId(), now);
            throw ApiException.invalidRefreshToken();
        }
        return issueTokens(user);
    }

    /** Idempotente: un token desconocido o ya revocado no produce error. */
    @Transactional
    public void logout(String rawToken) {
        refreshTokens.findByTokenHash(tokenService.hash(rawToken))
                .ifPresent(token -> refreshTokens.revoke(token.getId(), clock.instant()));
    }

    public UserResponse currentUser(UUID userId) {
        AppUser user = users.findById(userId).orElseThrow(ApiException::sessionNoLongerValid);
        if (user.getAccountStatus() == AccountStatus.DELETED) {
            throw ApiException.sessionNoLongerValid();
        }
        ensureCanSignIn(user);
        return UserResponse.from(user);
    }

    private void ensureCanSignIn(AppUser user) {
        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw ApiException.accountSuspended();
        }
        if (user.getAccountStatus() == AccountStatus.DELETED) {
            throw ApiException.invalidRefreshToken();
        }
        if (!user.isEmailVerified() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw ApiException.accountNotVerified();
        }
    }

    private AuthResponse issueTokens(AppUser user) {
        Instant now = clock.instant();
        String refreshToken = tokenService.createRefreshToken();
        refreshTokens.save(new RefreshToken(user.getId(), tokenService.hash(refreshToken),
                now, now.plus(properties.refreshTokenTtl())));
        return new AuthResponse(tokenService.createAccessToken(user), "Bearer",
                tokenService.accessTokenSeconds(), refreshToken, UserResponse.from(user));
    }
}
