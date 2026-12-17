package com.brightforth.hakikisha.dto;

import java.util.List;

/** One page of {@code GET /internal/accounts} on the wallet service. */
public record AccountsPage(List<AccountRow> content, int page, int totalPages) {}
