package com.brightforth.hakikisha.exceptions;

import org.springframework.http.HttpStatus;

/** A problem with credentials or a token. Shown as {"errorCode", "errorMessage"}. */
public class AuthException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final HttpStatus status;

    public AuthException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
