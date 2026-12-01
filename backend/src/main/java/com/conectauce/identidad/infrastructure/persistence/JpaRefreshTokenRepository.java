package com.conectauce.identidad.infrastructure.persistence;

import com.conectauce.identidad.domain.model.RefreshToken;
import com.conectauce.identidad.domain.repository.RefreshTokenRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Adaptador JPA del puerto {@link RefreshTokenRepository}. */
@Repository
class JpaRefreshTokenRepository implements RefreshTokenRepository {

    private final SpringDataRefreshTokenRepository jpa;

    JpaRefreshTokenRepository(SpringDataRefreshTokenRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return jpa.findByTokenHash(tokenHash);
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        return jpa.save(token);
    }

    @Override
    public int revoke(UUID tokenId, Instant now) {
        return jpa.revoke(tokenId, now);
    }

    @Override
    public int revokeAllByUserId(UUID userId, Instant now) {
        return jpa.revokeAllByUserId(userId, now);
    }
}
