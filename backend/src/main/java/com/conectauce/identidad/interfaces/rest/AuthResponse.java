package com.conectauce.identidad.interfaces.rest;

import com.conectauce.identidad.application.AuthSession;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken,
        UserResponse user) {

    public static AuthResponse from(AuthSession session) {
        return new AuthResponse(session.accessToken(), "Bearer", session.expiresInSeconds(),
                session.refreshToken(), UserResponse.from(session.user()));
    }

    @Override
    public String toString() {
        return "AuthResponse[accessToken=***, refreshToken=***, user=" + user + "]";
    }
}
