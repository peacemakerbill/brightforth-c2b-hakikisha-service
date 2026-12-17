package com.brightforth.hakikisha.controllers;

import com.brightforth.hakikisha.dto.NameLookupRequest;
import com.brightforth.hakikisha.dto.NameLookupResponse;
import com.brightforth.hakikisha.services.NameLookup;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Step 2: the account name for an account number. Needs the access token from step 1. */
@RestController
@RequestMapping("/api/v1/c2b/hakikisha")
public class NameLookupController {
    private final NameLookup lookup;

    public NameLookupController(NameLookup lookup) {
        this.lookup = lookup;
    }

    @PostMapping("/name-lookup")
    public ResponseEntity<NameLookupResponse> lookup(@RequestBody(required = false) NameLookupRequest request) {
        return ResponseEntity.ok(lookup.lookup(request));
    }
}
