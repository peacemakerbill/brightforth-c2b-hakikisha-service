package com.brightforth.hakikisha.dto;

/** Error body of the name lookup. */
public record ErrorResponse(String requestId, String errorMessage) {}
