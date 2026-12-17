package com.brightforth.hakikisha.controllers;

import com.brightforth.hakikisha.config.Settings;
import com.brightforth.hakikisha.models.LookupLog;
import com.brightforth.hakikisha.models.WalletAccount;
import com.brightforth.hakikisha.models.enums.LookupOutcome;
import com.brightforth.hakikisha.security.StaffInterceptor;
import com.brightforth.hakikisha.security.StaffTokens;
import com.brightforth.hakikisha.services.AccountMirror;
import com.brightforth.hakikisha.services.LookupSwitch;
import com.brightforth.hakikisha.utils.PhoneNumbers;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** For staff: is the lookup healthy, what did it answer lately, and who is in the copy of accounts. */
@RestController
public class AdminController {
    public record Toggle(boolean enabled) {}

    private final MongoTemplate mongo;
    private final Settings settings;
    private final AccountMirror mirror;
    private final LookupSwitch lookupSwitch;

    public AdminController(MongoTemplate mongo, Settings settings, AccountMirror mirror, LookupSwitch lookupSwitch) {
        this.mongo = mongo;
        this.settings = settings;
        this.mirror = mirror;
        this.lookupSwitch = lookupSwitch;
    }

    @GetMapping("/api/v1/admin/status")
    public Map<String, Object> status() {
        Date since = Date.from(Instant.now().minusSeconds(86400));
        Map<String, Long> last24h = new LinkedHashMap<>();
        for (LookupOutcome o : LookupOutcome.values()) {
            last24h.put(o.name(), mongo.count(Query.query(Criteria.where("at").gte(since).and("outcome").is(o)), LookupLog.class));
        }
        AccountMirror.State s = mirror.state();
        Map<String, Object> sync = new LinkedHashMap<>();
        sync.put("at", s.at());
        sync.put("ok", s.ok());
        sync.put("accounts", s.accounts());
        sync.put("error", s.error());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("enabled", lookupSwitch.on());
        out.put("shortcode", settings.shortcode);
        out.put("accountsStored", mongo.count(new Query(), WalletAccount.class));
        out.put("lastSync", sync);
        out.put("lookupsLast24h", last24h);
        return out;
    }

    @PostMapping("/api/v1/admin/lookup")
    public Map<String, Object> toggle(@RequestAttribute(StaffInterceptor.ATTRIBUTE) StaffTokens.Staff who, @RequestBody Toggle body) {
        if (!"ADMIN".equals(who.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only an administrator can change this");
        lookupSwitch.set(body.enabled(), who.userId());
        return Map.of("enabled", lookupSwitch.on());
    }

    @PostMapping("/api/v1/admin/sync")
    public Map<String, Object> syncNow() {
        try {
            long n = mirror.sync();
            if (n < 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "A sync is already running");
            return Map.of("saved", n);
        } catch (ResponseStatusException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The wallet service did not give its accounts: " + e.getMessage());
        }
    }

    @GetMapping("/api/v1/admin/lookups")
    public List<LookupLog> lookups(@RequestParam(defaultValue = "50") int limit) {
        Query q = new Query().with(Sort.by(Sort.Direction.DESC, "at")).limit(Math.max(1, Math.min(limit, 200)));
        return mongo.find(q, LookupLog.class);
    }

    @GetMapping("/api/v1/admin/accounts")
    public List<WalletAccount> accounts(@RequestParam String q) {
        String text = q == null ? "" : q.trim();
        if (text.length() < 3) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type at least 3 characters");
        String phone = PhoneNumbers.normalize(text);
        Criteria by = phone != null ? Criteria.where("_id").is(phone)
                : new Criteria().orOperator(Criteria.where("fullName").regex(Pattern.quote(text), "i"), Criteria.where("userId").is(text));
        return mongo.find(Query.query(by).limit(50), WalletAccount.class);
    }
}
