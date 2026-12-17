package com.brightforth.hakikisha.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.server.ResponseStatusException;

/** Lets only signed-in staff reach {@code /api/v1/admin}. The person is kept on the request for the controller. */
@Component
public class StaffInterceptor implements HandlerInterceptor {
    public static final String ATTRIBUTE = "brightforth.staff";
    private final StaffTokens tokens;

    public StaffInterceptor(StaffTokens tokens) {
        this.tokens = tokens;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equals(request.getMethod())) return true;
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in first");
        StaffTokens.Staff who = tokens.verify(header.substring(7))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "This is for Brightforth staff"));
        request.setAttribute(ATTRIBUTE, who);
        return true;
    }
}
