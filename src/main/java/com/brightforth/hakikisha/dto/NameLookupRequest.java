package com.brightforth.hakikisha.dto;

/**
 * Every field is a String on purpose. Safaricom's document lists the shortcode as a number but its own sample sends a
 * string, and the timestamp may be a UNIX value or ISO 8601. Jackson turns JSON numbers into Strings, so both work.
 */
public record NameLookupRequest(String requestId, String timestamp, String accountNumber, String shortcode) {}
