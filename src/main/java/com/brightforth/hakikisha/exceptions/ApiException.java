package com.brightforth.hakikisha.exceptions;

import org.springframework.http.HttpStatus;

/** A problem with a name lookup. Shown as {"requestId", "errorMessage"}, as Safaricom's specification describes. */
public class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final HttpStatus status;
    private final String requestId;

    public ApiException(HttpStatus status, String requestId, String message) {
        super(message);
        this.status = status;
        this.requestId = requestId;
    }

    public HttpStatus status() {
        return status;
    }

    public String requestId() {
        return requestId;
    }
}
