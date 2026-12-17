package com.brightforth.hakikisha.services;

import com.brightforth.hakikisha.config.Settings;
import com.brightforth.hakikisha.dto.NameLookupRequest;
import com.brightforth.hakikisha.dto.NameLookupResponse;
import com.brightforth.hakikisha.exceptions.ApiException;
import com.brightforth.hakikisha.models.WalletAccount;
import com.brightforth.hakikisha.models.enums.LookupOutcome;
import com.brightforth.hakikisha.utils.PhoneNumbers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Answers Safaricom's question "whose account is this?" before a customer's M-Pesa PIN prompt. The account number is the
 * customer's phone number. A number that is unknown, frozen, nameless or shared by two wallets all get the same answer,
 * "Invalid account number", so the lookup never tells a stranger which numbers have wallets.
 */
@Service
public class NameLookup {
    private static final Logger log = LoggerFactory.getLogger(NameLookup.class);
    private static final String INVALID_ACCOUNT = "Invalid account number";

    private final MongoTemplate mongo;
    private final Settings settings;
    private final LookupFallback fallback;
    private final LookupSwitch lookupSwitch;
    private final LookupAudit audit;

    public NameLookup(MongoTemplate mongo, Settings settings, LookupFallback fallback, LookupSwitch lookupSwitch, LookupAudit audit) {
        this.mongo = mongo;
        this.settings = settings;
        this.fallback = fallback;
        this.lookupSwitch = lookupSwitch;
        this.audit = audit;
    }

    public NameLookupResponse lookup(NameLookupRequest request) {
        if (request == null) throw refuse(LookupOutcome.MISSING_FIELDS, HttpStatus.UNPROCESSABLE_CONTENT, null, "Missing required fields", null);
        String id = request.requestId();
        String account = request.accountNumber();
        if (isBlank(account) || isBlank(request.shortcode())) {
            throw refuse(LookupOutcome.MISSING_FIELDS, HttpStatus.UNPROCESSABLE_CONTENT, id, "Missing required fields", account);
        }
        if (!lookupSwitch.on()) {
            throw refuse(LookupOutcome.SWITCHED_OFF, HttpStatus.INTERNAL_SERVER_ERROR, id, "Internal server error", account);
        }
        if (!settings.shortcode.equals(request.shortcode().trim())) {
            throw refuse(LookupOutcome.INVALID_SHORTCODE, HttpStatus.BAD_REQUEST, id, "Invalid shortcode", account);
        }
        String msisdn = PhoneNumbers.normalize(account);
        if (msisdn == null) throw refuse(LookupOutcome.INVALID_ACCOUNT, HttpStatus.BAD_REQUEST, id, INVALID_ACCOUNT, account);

        WalletAccount found = usable(msisdn, id);
        if (found == null && fallback.refresh()) found = usable(msisdn, id);
        if (found == null) throw refuse(LookupOutcome.INVALID_ACCOUNT, HttpStatus.BAD_REQUEST, id, INVALID_ACCOUNT, account);

        audit.record(id, LookupOutcome.FOUND, account);
        return new NameLookupResponse(id, request.timestamp(), found.fullName, account.trim(), settings.shortcode);
    }

    private WalletAccount usable(String msisdn, String requestId) {
        try {
            WalletAccount a = mongo.findById(msisdn, WalletAccount.class);
            return a != null && a.usable() ? a : null;
        } catch (RuntimeException e) {
            log.error("A name lookup could not read the database (request {}): {}", requestId, e.getMessage());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, requestId, "Internal server error");
        }
    }

    private ApiException refuse(LookupOutcome outcome, HttpStatus status, String requestId, String message, String account) {
        audit.record(requestId, outcome, account);
        return new ApiException(status, requestId, message);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
