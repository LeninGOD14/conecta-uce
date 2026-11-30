package com.conectauce.auth.dto;

import com.conectauce.usuario.AccountStatus;
import com.conectauce.usuario.AppUser;
import com.conectauce.usuario.UserRole;
import java.util.UUID;

public record AuthenticatedUserDto(
        UUID id,
        String institutionalEmail,
        String fullName,
        String faculty,
        String career,
        String avatarUrl,
        UserRole role,
        AccountStatus accountStatus,
        boolean emailVerified) {

    public static AuthenticatedUserDto from(AppUser user) {
        return new AuthenticatedUserDto(
                user.getId(),
                user.getInstitutionalEmail(),
                user.getFullName(),
                user.getFaculty(),
                user.getCareer(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getAccountStatus(),
                user.isEmailVerified());
    }
}
