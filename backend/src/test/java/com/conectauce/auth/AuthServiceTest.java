package com.conectauce.auth;

import static org.mockito.Mockito.when;

import com.conectauce.auth.dto.LoginRequest;
import com.conectauce.auth.dto.LoginResponse;
import com.conectauce.auth.exception.InvalidCredentialsException;
import com.conectauce.usuario.AccountStatus;
import com.conectauce.usuario.AppUser;
import com.conectauce.usuario.AppUserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private AppUser activeUser;
    private AppUser suspendedUser;
    private AppUser unverifiedUser;

    @BeforeEach
    void setUp() {
        activeUser = new AppUser();
        activeUser.setId(UUID.randomUUID());
        activeUser.setInstitutionalEmail("test@uce.edu.ec");
        activeUser.setPasswordHash("encodedPass");
        activeUser.setAccountStatus(AccountStatus.ACTIVE);
        activeUser.setEmailVerified(true);

        suspendedUser = new AppUser();
        suspendedUser.setId(UUID.randomUUID());
        suspendedUser.setInstitutionalEmail("suspend@uce.edu.ec");
        suspendedUser.setPasswordHash("encodedPass");
        suspendedUser.setAccountStatus(AccountStatus.SUSPENDED);
        suspendedUser.setEmailVerified(true);

        unverifiedUser = new AppUser();
        unverifiedUser.setId(UUID.randomUUID());
        unverifiedUser.setInstitutionalEmail("unverified@uce.edu.ec");
        unverifiedUser.setPasswordHash("encodedPass");
        unverifiedUser.setAccountStatus(AccountStatus.ACTIVE);
        unverifiedUser.setEmailVerified(false);
    }

    @Test
    @DisplayName("Login exitoso devuelve token")
    void loginSuccess() {
        when(appUserRepository.findByInstitutionalEmailIgnoreCase("test@uce.edu.ec"))
                .thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("plain", "encodedPass")).thenReturn(true);
        when(jwtService.generateAccessToken(activeUser)).thenReturn("jwt-token");
        when(jwtService.getAccessTokenTtlSeconds()).thenReturn(3600L);

        LoginRequest request = new LoginRequest("test@uce.edu.ec", "plain");
        LoginResponse response = authService.login(request);
        assert response.accessToken().equals("jwt-token");
        assert response.tokenType().equals("Bearer");
        assert response.expiresIn() == 3600L;
    }

    @Test
    @DisplayName("Credenciales inválidas lanza excepción")
    void loginInvalidCredentials() {
        when(appUserRepository.findByInstitutionalEmailIgnoreCase("unknown@uce.edu.ec"))
                .thenReturn(Optional.empty());
        LoginRequest request = new LoginRequest("unknown@uce.edu.ec", "any");
        try {
            authService.login(request);
            assert false; // should not reach
        } catch (InvalidCredentialsException e) {
            assert true;
        }
    }

    @Test
    @DisplayName("Cuenta suspendida lanza AccountAccessDeniedException")
    void loginSuspended() {
        when(appUserRepository.findByInstitutionalEmailIgnoreCase("suspend@uce.edu.ec"))
                .thenReturn(Optional.of(suspendedUser));
        when(passwordEncoder.matches("plain", "encodedPass")).thenReturn(true);
        LoginRequest request = new LoginRequest("suspend@uce.edu.ec", "plain");
        try {
            authService.login(request);
            assert false;
        } catch (com.conectauce.auth.exception.AccountAccessDeniedException e) {
            assert e.getCode().equals("ACCOUNT_SUSPENDED");
        }
    }

    @Test
    @DisplayName("Correo no verificado lanza AccountAccessDeniedException cuando la verificación es obligatoria")
    void loginUnverifiedWhenRequired() {
        // Force the service to require email verification via constructor argument
        AuthService service = new AuthService(appUserRepository, passwordEncoder, jwtService, true);
        when(appUserRepository.findByInstitutionalEmailIgnoreCase("unverified@uce.edu.ec"))
                .thenReturn(Optional.of(unverifiedUser));
        when(passwordEncoder.matches("plain", "encodedPass")).thenReturn(true);
        LoginRequest request = new LoginRequest("unverified@uce.edu.ec", "plain");
        try {
            service.login(request);
            assert false;
        } catch (com.conectauce.auth.exception.AccountAccessDeniedException e) {
            assert e.getCode().equals("EMAIL_NOT_VERIFIED");
        }
    }
}
