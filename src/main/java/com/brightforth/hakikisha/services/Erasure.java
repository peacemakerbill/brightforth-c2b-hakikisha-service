package com.brightforth.hakikisha.services;

import com.brightforth.hakikisha.clients.HttpClients;
import com.brightforth.hakikisha.clients.RevocationClient;
import com.brightforth.hakikisha.models.WalletAccount;
import java.time.Duration;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Removes a person's name from the copy of accounts once the auth service has erased their account. Asks auth for the
 * erased accounts every ten minutes and works through the ones not handled yet, so a service that was down catches up.
 * The ids handled are remembered, and the account sync leaves those people out, because the wallet service still lists
 * their account and would otherwise put the name back at the next sync.
 */
@Component
public class Erasure {
    private static final Logger log = LoggerFactory.getLogger(Erasure.class);
    static final String DONE = "erased_users";

    private final MongoTemplate mongo;
    private final RevocationClient auth;

    public Erasure(MongoTemplate mongo, @Value("${AUTH_SERVICE_URL:http://localhost:9101}") String authUrl,
                   @Value("${internal.api-key}") String internalKey) {
        this.mongo = mongo;
        this.auth = HttpClients.internal(RevocationClient.class, authUrl, internalKey, Duration.ofSeconds(8));
    }

    @Scheduled(fixedDelay = 600000, initialDelay = 30000)
    public void scheduled() {
        try {
            sweep();
        } catch (RuntimeException e) {
            log.warn("Could not check for erased accounts, will try again: {}", e.toString());
        }
    }

    /** One id per line, as auth sends them. Blank lines are skipped and each id is listed once. */
    static Set<String> parse(String body) {
        Set<String> ids = new LinkedHashSet<>();
        if (body == null) return ids;
        for (String line : body.split("\\R")) {
            String id = line.strip();
            if (!id.isEmpty()) ids.add(id);
        }
        return ids;
    }

    /** Takes the names of newly erased accounts out of the copy. Returns how many accounts were handled. */
    public synchronized int sweep() {
        Set<String> handled = known();
        int n = 0;
        for (String id : parse(auth.erasures())) {
            if (handled.contains(id)) continue;
            long removed = mongo.remove(Query.query(Criteria.where("userId").is(id)), WalletAccount.class).getDeletedCount();
            mongo.save(new Document("_id", id).append("at", new Date()), DONE);
            n++;
            if (removed > 0) log.info("Removed the copy of an erased account");
        }
        return n;
    }

    /** The accounts handled so far. Asks auth first, and uses what is stored when auth cannot be reached. */
    public Set<String> refresh() {
        try {
            sweep();
        } catch (RuntimeException e) {
            log.warn("Could not check for erased accounts, using the ones already known: {}", e.toString());
        }
        return known();
    }

    /** The accounts handled so far, as stored. */
    public Set<String> known() {
        Set<String> ids = new HashSet<>();
        for (Document d : mongo.findAll(Document.class, DONE)) ids.add(String.valueOf(d.get("_id")));
        return ids;
    }
}
