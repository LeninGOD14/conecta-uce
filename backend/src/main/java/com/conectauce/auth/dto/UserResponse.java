package com.conectauce.auth.dto;

import com.conectauce.usuario.model.AppUser;
import com.conectauce.usuario.model.UserRole;
import java.util.UUID;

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
