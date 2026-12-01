package com.conectauce.identidad.domain.repository;

import com.conectauce.identidad.domain.model.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    RefreshToken save(RefreshToken token);

    /** Revocación atómica: devuelve 0 si el token ya estaba revocado. */
    int revoke(UUID tokenId, Instant now);

    int revokeAllByUserId(UUID userId, Instant now);
}
