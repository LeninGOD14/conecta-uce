package com.conectauce.identidad.interfaces.rest;

import com.conectauce.identidad.application.UserRoleService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints administrativos de identidad protegidos por rol (RN-04). */
@RestController
@RequestMapping("/api/v1/admin/users")
public class UserAdminController {

    private final UserRoleService userRoleService;

    public UserAdminController(UserRoleService userRoleService) {
        this.userRoleService = userRoleService;
    }

    @PatchMapping("/{userId}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse changeRole(@PathVariable UUID userId, @Valid @RequestBody ChangeUserRoleRequest request) {
        return UserResponse.from(userRoleService.changeRole(userId, request.role()));
    }
}
