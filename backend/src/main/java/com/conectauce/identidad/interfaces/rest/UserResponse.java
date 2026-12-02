package com.conectauce.identidad.interfaces.rest;

import com.conectauce.identidad.domain.model.AppUser;
import com.conectauce.identidad.domain.model.UserRole;
import java.util.UUID;

/** Vista pública del usuario. Nunca incluye el hash de la contraseña. */
public record UserResponse(
        UUID id,
        String email,
        String fullName,
        UserRole role,
        String faculty,
        String career,
        String avatarUrl) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getInstitutionalEmail(), user.getFullName(),
                user.getRole(), user.getFaculty(), user.getCareer(), user.getAvatarUrl());
    }
}
