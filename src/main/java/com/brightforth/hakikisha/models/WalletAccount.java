package com.brightforth.hakikisha.models;

import java.util.Date;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** A copy of one wallet account. The id is the phone number in 254XXXXXXXXX form, which is the account number. */
@Document("wallet_accounts")
public class WalletAccount {
    @Id public String id;
    public String userId;
    public String accountNumber;
    public String fullName;
    public boolean frozen;
    /** More than one wallet claimed this number in the same sync. Lookups refuse it rather than guess whose name to give. */
    public boolean ambiguous;
    public Date syncedAt;

    public WalletAccount() {}

    public boolean usable() {
        return !frozen && !ambiguous && fullName != null && !fullName.isBlank();
    }
}
