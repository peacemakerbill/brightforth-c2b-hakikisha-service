package com.brightforth.hakikisha.clients;

import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** Ended sessions and erased accounts, one id per line, from the auth service. */
@HttpExchange
public interface RevocationClient {
    @GetExchange(url = "/internal/revocations", accept = "text/plain")
    String revocations();

    /** Ids of accounts that have been erased. */
    @GetExchange(url = "/internal/erasures", accept = "text/plain")
    String erasures();
}
