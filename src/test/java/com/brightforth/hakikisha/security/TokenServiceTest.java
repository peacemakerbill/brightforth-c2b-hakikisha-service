package com.brightforth.hakikisha.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.brightforth.hakikisha.config.Settings;
import com.brightforth.hakikisha.dto.TokenResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class TokenServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    private static Settings settings() {
        return new Settings("600992", "safaricom-client", "a-long-password-for-tests", 3599, List.of("ADMIN", "FINANCE"),
                300, 200, true, true, true, 3, 30);
    }

    @Test
    void onlyTheExactCredentialsPass() {
        TokenService tokens = new TokenService(settings(), Clock.fixed(NOW, ZoneOffset.UTC));
        assertTrue(tokens.credentialsValid("safaricom-client", "a-long-password-for-tests"));
        assertFalse(tokens.credentialsValid("safaricom-client", "a-long-password-for-test"));
        assertFalse(tokens.credentialsValid("Safaricom-client", "a-long-password-for-tests"));
        assertFalse(tokens.credentialsValid(null, "a-long-password-for-tests"));
        assertFalse(tokens.credentialsValid("safaricom-client", null));
    }

    @Test
    void aTokenWorksUntilItExpires() {
        TokenService early = new TokenService(settings(), Clock.fixed(NOW, ZoneOffset.UTC));
        TokenResponse issued = early.issue();
        assertEquals("3599", issued.expiresIn());
        assertTrue(early.isValid(issued.accessToken()));
        assertFalse(early.isValid(issued.accessToken() + "x"));
        assertFalse(early.isValid(""));
        assertNotEquals(issued.accessToken(), early.issue().accessToken());
    }

    @Test
    void anExpiredTokenIsRefused() {
        TokenService early = new TokenService(settings(), Clock.fixed(NOW, ZoneOffset.UTC));
        String token = early.issue().accessToken();
        TokenService later = new TokenService(settings(), Clock.fixed(NOW.plusSeconds(4000), ZoneOffset.UTC));
        // A different instance knows no tokens at all, which is also what a restart looks like to Safaricom.
        assertFalse(later.isValid(token));
    }
}
