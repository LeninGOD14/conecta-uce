package com.conectauce.identidad.domain.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.conectauce.shared.domain.DomainException;
import org.junit.jupiter.api.Test;

class AppUserTest {

    private static AppUser user(AccountStatus status, boolean verified) {
        return new AppUser("a@uce.edu.ec", "hash", "Usuario", status, verified);
    }

    private static String signInError(AppUser user) {
        return assertThrows(DomainException.class, user::assertCanSignIn).getCode();
    }

    @Test
    void shouldAllowOnlyActiveVerifiedAccounts() {
        assertDoesNotThrow(user(AccountStatus.ACTIVE, true)::assertCanSignIn);
        assertEquals("ACCOUNT_NOT_VERIFIED", signInError(user(AccountStatus.ACTIVE, false)));
        assertEquals("ACCOUNT_NOT_VERIFIED", signInError(user(AccountStatus.PENDING, true)));
        assertEquals("ACCOUNT_SUSPENDED", signInError(user(AccountStatus.SUSPENDED, true)));
    }

    @Test
    void shouldDefaultToStudentRole() {
        assertEquals(UserRole.STUDENT, user(AccountStatus.ACTIVE, true).getRole());
    }

    @Test
    void shouldValidateInstitutionalEmail() {
        assertTrue(InstitutionalEmail.isValid("a.b-c@uce.edu.ec"));
        assertFalse(InstitutionalEmail.isValid("a@uce.edu.ec.evil.com"));
        assertFalse(InstitutionalEmail.isValid(null));
        assertEquals("a@uce.edu.ec", InstitutionalEmail.normalize("  A@UCE.edu.ec "));
    }
}
