package com.brightforth.hakikisha.config;

import jakarta.annotation.PostConstruct;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Everything configurable, read once. The service refuses to start when a required value is missing or weak. */
@Component
public class Settings {
    public final String shortcode;
    public final String username;
    public final String password;
    public final long tokenTtlSeconds;
    public final List<String> staffRoles;
    public final int syncIntervalSeconds;
    public final int pageSize;
    public final boolean syncEnabled;
    public final boolean deleteStale;
    public final boolean fallbackEnabled;
    public final int fallbackWaitSeconds;
    public final int fallbackCooldownSeconds;

    public Settings(@Value("${hakikisha.shortcode}") String shortcode,
                    @Value("${hakikisha.auth.username}") String username,
                    @Value("${hakikisha.auth.password}") String password,
                    @Value("${hakikisha.auth.token-ttl-seconds}") long tokenTtlSeconds,
                    @Value("${hakikisha.staff-roles}") List<String> staffRoles,
                    @Value("${hakikisha.sync.interval-seconds}") int syncIntervalSeconds,
                    @Value("${hakikisha.sync.page-size}") int pageSize,
                    @Value("${hakikisha.sync.enabled}") boolean syncEnabled,
                    @Value("${hakikisha.sync.delete-stale}") boolean deleteStale,
                    @Value("${hakikisha.sync.fallback.enabled}") boolean fallbackEnabled,
                    @Value("${hakikisha.sync.fallback.wait-seconds}") int fallbackWaitSeconds,
                    @Value("${hakikisha.sync.fallback.cooldown-seconds}") int fallbackCooldownSeconds) {
        this.shortcode = shortcode.trim();
        this.username = username;
        this.password = password;
        this.tokenTtlSeconds = tokenTtlSeconds;
        this.staffRoles = staffRoles.stream().map(r -> r.trim().toUpperCase()).filter(r -> !r.isEmpty()).toList();
        this.syncIntervalSeconds = syncIntervalSeconds;
        this.pageSize = pageSize;
        this.syncEnabled = syncEnabled;
        this.deleteStale = deleteStale;
        this.fallbackEnabled = fallbackEnabled;
        this.fallbackWaitSeconds = fallbackWaitSeconds;
        this.fallbackCooldownSeconds = fallbackCooldownSeconds;
    }

    @PostConstruct
    void check() {
        if (shortcode.isEmpty()) throw new IllegalStateException("HAKIKISHA_SHORTCODE is empty. Set it to your paybill number");
        if (username.isBlank() || password.length() < 16) {
            throw new IllegalStateException("HAKIKISHA_USERNAME must be set and HAKIKISHA_PASSWORD must be at least 16 characters");
        }
        if (username.equals(password)) throw new IllegalStateException("HAKIKISHA_USERNAME and HAKIKISHA_PASSWORD must differ");
        if (tokenTtlSeconds < 60) throw new IllegalStateException("HAKIKISHA_TOKEN_TTL_SECONDS must be at least 60");
    }
}
