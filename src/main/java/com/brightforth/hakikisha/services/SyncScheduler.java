package com.brightforth.hakikisha.services;

import com.brightforth.hakikisha.config.Settings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Runs the account sync when the service starts and then on a timer. A failed run is logged and tried again later. */
@Component
public class SyncScheduler {
    private static final Logger log = LoggerFactory.getLogger(SyncScheduler.class);
    private final AccountMirror mirror;
    private final Settings settings;
    private volatile boolean failing = false;

    public SyncScheduler(AccountMirror mirror, Settings settings) {
        this.mirror = mirror;
        this.settings = settings;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStart() {
        run();
    }

    @Scheduled(initialDelayString = "PT${hakikisha.sync.interval-seconds}S", fixedDelayString = "PT${hakikisha.sync.interval-seconds}S")
    public void onTimer() {
        run();
    }

    private void run() {
        if (!settings.syncEnabled) return;
        try {
            long n = mirror.sync();
            if (n >= 0 && failing) log.info("The wallet service answers again. Sync recovered");
            if (n >= 0) failing = false;
        } catch (ResourceAccessException e) {
            failing = true;
            log.warn("The wallet service did not answer. Lookups keep using the data already stored. Trying again in {} seconds",
                    settings.syncIntervalSeconds);
        } catch (RestClientResponseException e) {
            failing = true;
            int status = e.getStatusCode().value();
            log.warn("The wallet service answered {}{}. Trying again in {} seconds", status,
                    status == 401 || status == 403 ? " (check that INTERNAL_API_KEY matches the wallet service)" : "", settings.syncIntervalSeconds);
        } catch (RuntimeException e) {
            failing = true;
            log.warn("The account sync failed: {}", e.getMessage());
        }
    }
}
