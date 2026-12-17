package com.brightforth.hakikisha.models;

import com.brightforth.hakikisha.models.enums.LookupOutcome;
import java.util.Date;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** One answered lookup. The account number is masked, and the name is never stored. Removed after 30 days. */
@Document("lookup_log")
public class LookupLog {
    @Id public String id;
    public String requestId;
    public Date at;
    public LookupOutcome outcome;
    public String account;

    public LookupLog() {}
}
