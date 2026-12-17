package com.brightforth.hakikisha.services;

import com.brightforth.hakikisha.models.LookupLog;
import com.brightforth.hakikisha.models.enums.LookupOutcome;
import com.brightforth.hakikisha.utils.PhoneNumbers;
import com.mongodb.client.model.IndexOptions;
import java.util.Date;
import java.util.concurrent.TimeUnit;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

/** Keeps a short record of every lookup, so a payment that was refused can be explained. Never holds a name. */
@Service
public class LookupAudit {
    private static final Logger log = LoggerFactory.getLogger(LookupAudit.class);
    private final MongoTemplate mongo;

    public LookupAudit(MongoTemplate mongo) {
        this.mongo = mongo;
        try {
            mongo.getCollection("lookup_log").createIndex(new Document("at", 1), new IndexOptions().expireAfter(30L, TimeUnit.DAYS));
        } catch (RuntimeException e) {
            log.warn("Could not create the index on lookup_log: {}", e.getMessage());
        }
    }

    public void record(String requestId, LookupOutcome outcome, String accountNumber) {
        try {
            LookupLog row = new LookupLog();
            row.requestId = requestId;
            row.at = new Date();
            row.outcome = outcome;
            String key = PhoneNumbers.normalize(accountNumber);
            row.account = key == null ? "not a phone number" : PhoneNumbers.mask(key);
            mongo.insert(row);
        } catch (RuntimeException e) {
            log.warn("Could not record a lookup: {}", e.getMessage());
        }
    }
}
