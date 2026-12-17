package com.brightforth.hakikisha.controllers;

import com.brightforth.hakikisha.dto.TokenResponse;
import com.brightforth.hakikisha.exceptions.AuthException;
import com.brightforth.hakikisha.security.TokenService;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Step 1: Safaricom swaps its Basic credentials for an access token. */
@RestController
public class TokenController {
    private static final Logger log = LoggerFactory.getLogger(TokenController.class);
    private static final String BASIC = "Basic ";
    private static final String INVALID = "Client credentials are invalid";
    private final TokenService tokens;

    public TokenController(TokenService tokens) {
        this.tokens = tokens;
    }

    @PostMapping("/oauth2/v1/generate")
    public ResponseEntity<TokenResponse> generate(@RequestParam(name = "grant_type", required = false) String grantType,
                                                  @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String[] credentials = decode(authorization);
        if (credentials == null) {
            log.warn("Token request refused: no Basic Authorization header");
            throw new AuthException(HttpStatus.UNAUTHORIZED, INVALID);
        }
        if (!tokens.credentialsValid(credentials[0], credentials[1])) {
            log.warn("Token request refused: the credentials do not match");
            throw new AuthException(HttpStatus.UNAUTHORIZED, INVALID);
        }
        if (!"client_credentials".equals(grantType)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "grant_type must be client_credentials");
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(tokens.issue());
    }

    /** Returns user name and password, or null when the header is missing or malformed. */
    private static String[] decode(String header) {
        if (header == null || !header.regionMatches(true, 0, BASIC, 0, BASIC.length())) return null;
        try {
            String text = new String(Base64.getDecoder().decode(header.substring(BASIC.length()).trim()), StandardCharsets.UTF_8);
            int colon = text.indexOf(':');
            return colon < 0 ? null : new String[] {text.substring(0, colon), text.substring(colon + 1)};
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
