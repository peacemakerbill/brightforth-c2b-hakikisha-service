package com.brightforth.hakikisha.security;

import com.brightforth.hakikisha.config.JwtKeys;
import com.brightforth.hakikisha.config.Settings;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.security.PublicKey;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Checks the token the auth service gave a signed-in person, and says whether they are staff. */
@Component
public class StaffTokens {
    public record Staff(String userId, String role) {}

    private final PublicKey key;
    private final Settings settings;

    public StaffTokens(Settings settings, @Value("${jwt.public-key}") String publicKey,
                       @Value("${internal.api-key}") String internalKey,
                       @Value("${AUTH_SERVICE_URL:http://localhost:9101}") String authUrl) {
        if (internalKey.length() < 32) throw new IllegalStateException("INTERNAL_API_KEY must be at least 32 characters");
        this.settings = settings;
        this.key = JwtKeys.publicKey(publicKey);
        Revoked.start(authUrl, internalKey);
    }

    /** The user id of a genuine, current access token of any role, for a person's own data. Empty for anything else. */
    public Optional<String> person(String bearer) {
        if (bearer == null || bearer.isBlank()) return Optional.empty();
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(bearer.trim()).getPayload();
            String role = c.get("role", String.class);
            String id = c.getSubject();
            if (role == null || role.isBlank() || id == null || id.isBlank() || Revoked.is(c.get("sid", String.class))) return Optional.empty();
            return Optional.of(id);
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    public Optional<Staff> verify(String bearer) {
        if (bearer == null || bearer.isBlank()) return Optional.empty();
        try {
            Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(bearer.trim()).getPayload();
            String role = c.get("role", String.class);
            if (role == null || !settings.staffRoles.contains(role) || Revoked.is(c.get("sid", String.class))) return Optional.empty();
            if (Boolean.TRUE.equals(c.get("unactivated", Boolean.class))) return Optional.empty();
            return Optional.of(new Staff(c.getSubject(), role));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
