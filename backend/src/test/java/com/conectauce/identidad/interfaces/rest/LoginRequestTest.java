package com.conectauce.identidad.interfaces.rest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class LoginRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void shouldAcceptAndNormalizeInstitutionalEmail() {
        LoginRequest request = new LoginRequest("  JCChimaro@UCE.edu.ec ", "secreta123");

        assertEquals("jcchimaro@uce.edu.ec", request.email());
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void shouldRejectOtherDomains() {
        for (String email : new String[] {"a@gmail.com", "a@uce.edu.ec.evil.com", "a@sub.uce.edu.ec",
                "@uce.edu.ec", "a@uceXedu.ec"}) {
            assertFalse(validator.validate(new LoginRequest(email, "secreta123")).isEmpty(), email);
        }
    }

    @Test
    void shouldRequireBothFields() {
        assertEquals(2, validator.validate(new LoginRequest("", "")).size());
    }

    @Test
    void shouldNotPrintPassword() {
        assertFalse(new LoginRequest("a@uce.edu.ec", "secreta123").toString().contains("secreta123"));
    }
}
