package com.brightforth.hakikisha.security;

import com.brightforth.hakikisha.config.Settings;
import com.brightforth.hakikisha.dto.TokenResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Checks the credentials Safaricom was given and issues access tokens. Tokens are random, opaque and held in memory only,
 * so a restart ends them and Safaricom simply asks for a new one.
 */
@Service
public class TokenService {
    private final Settings settings;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();

    @Autowired
    public TokenService(Settings settings) {
        this(settings, Clock.systemUTC());
    }

    TokenService(Settings settings, Clock clock) {
        this.settings = settings;
        this.clock = clock;
    }

    /** Compares both fields in constant time, and never stops early on the user name. */
    public boolean credentialsValid(String username, String password) {
        if (username == null || password == null) return false;
        boolean user = MessageDigest.isEqual(username.getBytes(StandardCharsets.UTF_8), settings.username.getBytes(StandardCharsets.UTF_8));
        boolean pass = MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8), settings.password.getBytes(StandardCharsets.UTF_8));
        return user & pass;
    }

    public TokenResponse issue() {
        Instant now = clock.instant();
        tokens.values().removeIf(expiry -> !expiry.isAfter(now));
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        tokens.put(token, now.plusSeconds(settings.tokenTtlSeconds));
        return new TokenResponse(token, String.valueOf(settings.tokenTtlSeconds));
    }

    public boolean isValid(String token) {
        if (token == null || token.isBlank()) return false;
        Instant expiry = tokens.get(token);
        if (expiry == null) return false;
        if (!expiry.isAfter(clock.instant())) {
            tokens.remove(token);
            return false;
        }
        return true;
    }
}
