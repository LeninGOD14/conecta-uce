package com.conectauce.identidad.application;

import com.conectauce.identidad.domain.model.AppUser;

/** Resultado de login y refresh: tokens emitidos y el usuario autenticado. */
public record AuthSession(String accessToken, long expiresInSeconds, String refreshToken, AppUser user) {

    @Override
    public String toString() {
        return "AuthSession[accessToken=***, refreshToken=***, user=" + user.getId() + "]";
    }
}
