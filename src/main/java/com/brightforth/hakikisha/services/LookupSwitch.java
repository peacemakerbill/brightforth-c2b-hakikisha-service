package com.brightforth.hakikisha.services;

import java.util.Date;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

/** A switch staff can turn off if the lookup must stop answering, for example while a data problem is investigated. */
@Service
public class LookupSwitch {
    private static final String COLLECTION = "settings";
    private static final String ID = "lookup-enabled";
    private final MongoTemplate mongo;
    private volatile boolean enabled = true;
    private volatile long checked = 0;

    public LookupSwitch(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public boolean on() {
        long now = System.currentTimeMillis();
        if (now - checked > 5000) {
            try {
                Document d = mongo.findById(ID, Document.class, COLLECTION);
                enabled = d == null || !Boolean.FALSE.equals(d.getBoolean("value"));
                checked = now;
            } catch (RuntimeException e) {
                // The database is not answering. Keep the last known state.
            }
        }
        return enabled;
    }

    public void set(boolean value, String who) {
        mongo.upsert(Query.query(Criteria.where("_id").is(ID)),
                new Update().set("value", value).set("by", who).set("at", new Date()), COLLECTION);
        enabled = value;
        checked = System.currentTimeMillis();
    }
}
