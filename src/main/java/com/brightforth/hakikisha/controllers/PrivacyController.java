package com.brightforth.hakikisha.controllers;

import com.brightforth.hakikisha.models.WalletAccount;
import com.brightforth.hakikisha.security.PersonInterceptor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RestController;

/** What this service keeps about the signed-in person, for their data export. */
@RestController
public class PrivacyController {
    private final MongoTemplate mongo;

    public PrivacyController(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    /**
     * The copy of the person's wallet account that answers name lookups. The lookup log holds no name and only a masked
     * number that cannot be traced to one person, so it is not part of this.
     */
    @GetMapping("/api/v1/privacy/export")
    public Map<String, Object> export(@RequestAttribute(PersonInterceptor.ATTRIBUTE) String userId) {
        Map<String, Object> out = new LinkedHashMap<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (WalletAccount a : mongo.find(Query.query(Criteria.where("userId").is(userId)), WalletAccount.class)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("accountNumber", a.accountNumber);
            row.put("fullName", a.fullName);
            row.put("frozen", a.frozen);
            row.put("ambiguous", a.ambiguous);
            row.put("syncedAt", a.syncedAt);
            rows.add(row);
        }
        if (!rows.isEmpty()) out.put("wallet_accounts", rows);
        return out;
    }
}
