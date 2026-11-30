package com.conectauce.auth.exception;

public class AccountAccessDeniedException extends RuntimeException {

    private final String code;

    public AccountAccessDeniedException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
