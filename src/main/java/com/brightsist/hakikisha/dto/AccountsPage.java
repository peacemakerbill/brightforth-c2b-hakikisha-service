package com.brightsist.hakikisha.dto;

import java.util.List;

/** One page of {@code GET /internal/accounts} on the wallet service. */
public record AccountsPage(List<AccountRow> content, int page, int totalPages) {}
