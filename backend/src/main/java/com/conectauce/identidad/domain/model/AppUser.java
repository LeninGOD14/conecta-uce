package com.conectauce.identidad.domain.model;

import com.conectauce.identidad.domain.IdentityErrors;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Raíz del agregado Usuario. Se mapea con JPA directamente (decisión pragmática, ver docs/ARCHITECTURE.md). */
@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "institutional_email", nullable = false, unique = true, length = 254)
    private String institutionalEmail;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 160)
    private String fullName;

    @Column(length = 120)
    private String faculty;

    @Column(length = 120)
    private String career;

    @Column(name = "avatar_url", columnDefinition = "text")
    private String avatarUrl;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 20)
    private AccountStatus accountStatus = AccountStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role = UserRole.STUDENT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected AppUser() {
        // Requerido por JPA.
    }

    public AppUser(String institutionalEmail, String passwordHash, String fullName,
            AccountStatus accountStatus, boolean emailVerified) {
        this.institutionalEmail = institutionalEmail;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.accountStatus = accountStatus;
        this.emailVerified = emailVerified;
    }

    public boolean isDeleted() {
        return accountStatus == AccountStatus.DELETED;
    }

    /**
     * Regla de acceso: solo inician sesión las cuentas verificadas y activas. Una cuenta eliminada
     * se trata antes, en cada caso de uso, porque el error que corresponde depende del flujo.
     */
    public void assertCanSignIn() {
        if (accountStatus == AccountStatus.SUSPENDED) {
            throw IdentityErrors.accountSuspended();
        }
        if (!emailVerified || accountStatus != AccountStatus.ACTIVE) {
            throw IdentityErrors.accountNotVerified();
        }
    }

    public UUID getId() {
        return id;
    }

    public String getInstitutionalEmail() {
        return institutionalEmail;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public String getFaculty() {
        return faculty;
    }

    public String getCareer() {
        return career;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public UserRole getRole() {
        return role;
    }

    public void changeRole(UserRole newRole) {
        if (newRole == null) {
            throw new IllegalArgumentException("El rol no puede ser nulo");
        }
        this.role = newRole;
        this.updatedAt = Instant.now();
    }

    public void suspend() {
        this.accountStatus = AccountStatus.SUSPENDED;
        this.updatedAt = Instant.now();
    }
}
