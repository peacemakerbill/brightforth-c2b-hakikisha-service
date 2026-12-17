package com.brightforth.hakikisha.exceptions;

import com.brightforth.hakikisha.dto.AuthErrorResponse;
import com.brightforth.hakikisha.dto.ErrorResponse;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<AuthErrorResponse> auth(AuthException e) {
        return ResponseEntity.status(e.status()).body(new AuthErrorResponse(String.valueOf(e.status().value()), e.getMessage()));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> api(ApiException e) {
        return ResponseEntity.status(e.status()).body(new ErrorResponse(e.requestId(), e.getMessage()));
    }

    /** A missing or unreadable JSON body is a 422, as the specification says for missing fields. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT).body(new ErrorResponse(null, "Missing required fields"));
    }

    /** For the staff endpoints, which answer with a plain message. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", String.valueOf(e.getReason())));
    }
}
