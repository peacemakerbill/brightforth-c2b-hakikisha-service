package com.brightforth.hakikisha.services;

import com.brightforth.hakikisha.config.Settings;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

/**
 * When a lookup finds no usable account, refreshes the copy once and looks again. The wait is short because Safaricom
 * allows only a few seconds, and refreshes are spaced out so unknown numbers cannot flood the wallet service.
 */
@Service
public class LookupFallback implements DisposableBean {
    private static final Logger log = LoggerFactory.getLogger(LookupFallback.class);
    private final AccountMirror mirror;
    private final Settings settings;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "lookup-fallback");
        t.setDaemon(true);
        return t;
    });
    private CompletableFuture<Void> current;
    private Instant lastStart = Instant.EPOCH;

    public LookupFallback(AccountMirror mirror, Settings settings) {
        this.mirror = mirror;
        this.settings = settings;
    }

    /** True when a refresh finished in time, so a second look is worth it. */
    public boolean refresh() {
        if (!settings.syncEnabled || !settings.fallbackEnabled) return false;
        CompletableFuture<Void> attempt;
        synchronized (this) {
            if (current != null && !current.isDone()) {
                attempt = current;
            } else if (Duration.between(lastStart, Instant.now()).getSeconds() < settings.fallbackCooldownSeconds) {
                return false;
            } else {
                lastStart = Instant.now();
                current = CompletableFuture.runAsync(this::run, executor);
                attempt = current;
            }
        }
        try {
            attempt.get(settings.fallbackWaitSeconds, TimeUnit.SECONDS);
            return true;
        } catch (TimeoutException e) {
            return false;
        } catch (ExecutionException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private void run() {
        try {
            mirror.sync();
        } catch (RuntimeException e) {
            log.warn("The refresh before a lookup failed: {}", e.getMessage());
        }
    }

    @Override
    public void destroy() {
        executor.shutdownNow();
    }
}
