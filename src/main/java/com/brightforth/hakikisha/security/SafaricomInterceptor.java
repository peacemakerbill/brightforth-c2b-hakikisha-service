package com.brightforth.hakikisha.security;

import com.brightforth.hakikisha.exceptions.AuthException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Requires the access token Safaricom got from the token endpoint. */
@Component
public class SafaricomInterceptor implements HandlerInterceptor {
    private static final String PREFIX = "Bearer ";
    private final TokenService tokens;

    public SafaricomInterceptor(TokenService tokens) {
        this.tokens = tokens;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) return true;
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Missing or invalid access token");
        }
        if (!tokens.isValid(header.substring(PREFIX.length()).trim())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Invalid or expired access token");
        }
        return true;
    }
}
