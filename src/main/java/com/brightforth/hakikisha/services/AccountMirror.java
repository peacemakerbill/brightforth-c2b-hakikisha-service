package com.brightforth.hakikisha.services;

import com.brightforth.hakikisha.clients.HttpClients;
import com.brightforth.hakikisha.clients.WalletClient;
import com.brightforth.hakikisha.config.Settings;
import com.brightforth.hakikisha.dto.AccountRow;
import com.brightforth.hakikisha.dto.AccountsPage;
import com.brightforth.hakikisha.models.WalletAccount;
import com.brightforth.hakikisha.utils.PhoneNumbers;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

/**
 * Keeps a copy of the wallet service's accounts, so a lookup never waits for another service. Safaricom allows only a few
 * seconds for an answer. Accounts the auth service has erased are left out of the copy.
 */
@Service
public class AccountMirror {
    private static final Logger log = LoggerFactory.getLogger(AccountMirror.class);

    public record State(Instant at, boolean ok, long accounts, String error) {}

    private final WalletClient wallet;
    private final MongoTemplate mongo;
    private final Settings settings;
    private final Erasure erasure;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile State last = new State(null, false, 0, "No sync has run yet");

    public AccountMirror(Settings settings, MongoTemplate mongo, Erasure erasure,
                         @Value("${wallet.service.url}") String walletUrl,
                         @Value("${internal.api-key}") String internalKey,
                         @Value("${hakikisha.sync.read-timeout-seconds}") int readTimeoutSeconds) {
        this.settings = settings;
        this.mongo = mongo;
        this.erasure = erasure;
        this.wallet = HttpClients.internal(WalletClient.class, walletUrl, internalKey, Duration.ofSeconds(readTimeoutSeconds));
    }

    public State state() {
        return last;
    }

    /**
     * Copies every account. Returns how many were saved, or -1 if another sync is already running. Accounts the wallet no
     * longer lists are removed, but only after a complete run that returned something, so a wallet that is half started
     * can never empty the lookup.
     */
    public long sync() {
        if (!running.compareAndSet(false, true)) return -1;
        Date started = new Date();
        try {
            // People whose account was erased stay out of the copy, although the wallet service still lists their account.
            Set<String> erased = erasure.refresh();
            Set<String> keys = new HashSet<>();
            long saved = 0;
            int page = 0;
            int pages;
            do {
                AccountsPage p = wallet.accounts(page, settings.pageSize);
                if (p == null || p.content() == null) throw new IllegalStateException("The wallet service sent no list");
                for (AccountRow r : p.content()) {
                    if (r.userId() != null && erased.contains(r.userId())) continue;
                    String key = PhoneNumbers.normalize(r.accountNumber());
                    if (key == null) continue;
                    if (!keys.add(key)) {
                        // Two wallets claim one number. Never guess whose name to give.
                        mongo.updateFirst(Query.query(Criteria.where("_id").is(key)), Update.update("ambiguous", true), WalletAccount.class);
                        log.warn("Two wallets list the same number {}", PhoneNumbers.mask(key));
                        continue;
                    }
                    WalletAccount a = new WalletAccount();
                    a.id = key;
                    a.userId = r.userId();
                    a.accountNumber = key;
                    a.fullName = r.fullName();
                    a.frozen = r.frozen();
                    a.syncedAt = started;
                    if (a.fullName == null || a.fullName.isBlank()) {
                        WalletAccount old = mongo.findById(key, WalletAccount.class);
                        if (old != null) a.fullName = old.fullName;
                    }
                    mongo.save(a);
                    saved++;
                }
                pages = Math.max(p.totalPages(), 1);
                page++;
            } while (page < pages);
            long removed = 0;
            if (settings.deleteStale && saved > 0) {
                removed = mongo.remove(Query.query(Criteria.where("syncedAt").lt(started)), WalletAccount.class).getDeletedCount();
            }
            last = new State(Instant.now(), true, saved, null);
            log.info("Account sync finished: {} saved, {} removed", saved, removed);
            return saved;
        } catch (RuntimeException e) {
            last = new State(Instant.now(), false, 0, e.getMessage());
            throw e;
        } finally {
            running.set(false);
        }
    }
}
