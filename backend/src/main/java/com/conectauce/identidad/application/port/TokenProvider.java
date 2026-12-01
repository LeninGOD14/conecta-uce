package com.conectauce.identidad.application.port;

import com.conectauce.identidad.domain.model.AppUser;
import java.time.Duration;

/** Emisión de tokens de sesión. Implementado con JWT en infrastructure/security. */
public interface TokenProvider {

    String createAccessToken(AppUser user);

    long accessTokenTtlSeconds();

    /** Token opaco aleatorio que el cliente usa para renovar la sesión. */
    String createRefreshToken();

    Duration refreshTokenTtl();

    /** Hash con el que se guarda y se busca un refresh token. */
    String hash(String rawToken);
}
