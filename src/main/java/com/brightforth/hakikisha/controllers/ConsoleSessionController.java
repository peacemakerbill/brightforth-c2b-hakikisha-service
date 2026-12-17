package com.brightforth.hakikisha.controllers;

import com.brightforth.hakikisha.config.Settings;
import com.brightforth.hakikisha.dto.ConsoleSession;
import com.brightforth.hakikisha.dto.TokenResponse;
import com.brightforth.hakikisha.exceptions.AuthException;
import com.brightforth.hakikisha.security.StaffTokens;
import com.brightforth.hakikisha.security.TokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Lets signed-in staff try the lookup without ever seeing the credentials Safaricom uses. */
@RestController
public class ConsoleSessionController {
    private static final Logger log = LoggerFactory.getLogger(ConsoleSessionController.class);
    private final StaffTokens staff;
    private final TokenService tokens;
    private final Settings settings;

    public ConsoleSessionController(StaffTokens staff, TokenService tokens, Settings settings) {
        this.staff = staff;
        this.tokens = tokens;
        this.settings = settings;
    }

    @GetMapping("/console/v1/session")
    public ResponseEntity<ConsoleSession> session(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Sign in to Brightforth first");
        }
        StaffTokens.Staff who = staff.verify(authorization.substring(7))
                .orElseThrow(() -> new AuthException(HttpStatus.FORBIDDEN, "The name lookup is for Brightforth staff"));
        TokenResponse token = tokens.issue();
        log.info("A lookup session was issued to a {} account", who.role());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ConsoleSession(settings.shortcode, token.accessToken(), token.expiresIn()));
    }
}
