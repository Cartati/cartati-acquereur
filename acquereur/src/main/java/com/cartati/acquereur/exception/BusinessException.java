package com.cartati.acquereur.exception;

import org.springframework.http.HttpStatus;

public class BusinessException extends RuntimeException {
    public final HttpStatus status;

    public BusinessException(HttpStatus status, String code) {
        super(code);
        this.status = status;
    }

    public static BusinessException conflict(String code) {
        return new BusinessException(HttpStatus.CONFLICT, code);
    }

    public static BusinessException invalid() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
    }

    public static BusinessException missing() {
        return new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND");
    }
}
