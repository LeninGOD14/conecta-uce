package com.conectauce.auth;

import com.conectauce.auth.dto.AuthenticatedUserDto;
import com.conectauce.auth.dto.LoginRequest;
import com.conectauce.auth.dto.LoginResponse;
import com.conectauce.auth.exception.AccountAccessDeniedException;
import com.conectauce.auth.exception.InvalidCredentialsException;
import com.conectauce.usuario.AccountStatus;
import com.conectauce.usuario.AppUser;
import com.conectauce.usuario.AppUserRepository;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orquesta la autenticación por correo institucional y contraseña con verificación BCrypt.
 */
@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final boolean requireEmailVerification;

    public AuthService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            @Value("${app.auth.require-email-verification:true}") boolean requireEmailVerification) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.requireEmailVerification = requireEmailVerification;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        AppUser user = appUserRepository.findByInstitutionalEmailIgnoreCase(normalizedEmail)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        validateAccountAccess(user);

        String accessToken = jwtService.generateAccessToken(user);
        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                AuthenticatedUserDto.from(user));
    }

    private void validateAccountAccess(AppUser user) {
        AccountStatus status = user.getAccountStatus();
        if (status == AccountStatus.DELETED) {
            throw new InvalidCredentialsException();
        }
        if (status == AccountStatus.SUSPENDED) {
            throw new AccountAccessDeniedException(
                    "ACCOUNT_SUSPENDED",
                    "Tu cuenta se encuentra suspendida. Contacta con moderación.");
        }
        if (requireEmailVerification && (!user.isEmailVerified() || status == AccountStatus.PENDING)) {
            throw new AccountAccessDeniedException(
                    "EMAIL_NOT_VERIFIED",
                    "Debes verificar tu correo institucional antes de iniciar sesión.");
        }
    }
}
