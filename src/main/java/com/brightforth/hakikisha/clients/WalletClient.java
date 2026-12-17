package com.brightforth.hakikisha.clients;

import com.brightforth.hakikisha.dto.AccountsPage;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/** The wallet service's list of accounts that can receive paybill payments. */
@HttpExchange
public interface WalletClient {
    @GetExchange(url = "/internal/accounts")
    AccountsPage accounts(@RequestParam("page") int page, @RequestParam("size") int size);
}
