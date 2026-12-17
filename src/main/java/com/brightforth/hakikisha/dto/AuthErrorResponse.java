package com.brightforth.hakikisha.dto;

/** Error body of the token endpoint and the bearer check. */
public record AuthErrorResponse(String errorCode, String errorMessage) {}
