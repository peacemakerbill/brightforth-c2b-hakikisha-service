package com.brightforth.hakikisha.dto;

/** One wallet account as the wallet service lists it. */
public record AccountRow(String userId, String accountNumber, String fullName, boolean frozen) {}
