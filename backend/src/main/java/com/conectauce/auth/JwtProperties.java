package com.conectauce.auth;

import java.nio.charset.StandardCharsets;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth.jwt")
public record JwtProperties(String secret, String issuer, long accessTokenTtlSeconds) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException(
                    "app.auth.jwt.secret debe tener al menos 32 bytes para firma HS256");
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "conectauce-api";
        }
        if (accessTokenTtlSeconds <= 0) {
            throw new IllegalArgumentException(
                    "app.auth.jwt.access-token-ttl-seconds debe ser mayor que 0");
        }
    }
}
