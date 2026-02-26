package com.enterprise.userservice.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import java.security.Key;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * JWT Utility
 * 
 * Features:
 * - Specific exception handling for different error types
 * - Comprehensive claims validation
 * - Security event logging
 * - Token validation with detailed error reporting
 * - JTI (JWT ID) support for token tracking
 * - Algorithm validation
 */
@Component
public class JwtUtil {
    
    private static final Logger logger = LoggerFactory.getLogger(JwtUtil.class);
    private static final String BEARER_PREFIX = "Bearer ";
    private final Key key;
    private final String expectedIssuer;

    public JwtUtil(
            @Value("${spring.security.oauth2.resourceserver.jwt.secret}") String jwtSecret,
            @Value("${jwt.issuer:auth-service}") String issuer) {
        
        // Validate secret
        if (jwtSecret == null || jwtSecret.length() < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 characters long for HS256");
        }
        this.key = Keys.hmacShaKeyFor(jwtSecret.getBytes());
        this.expectedIssuer = issuer;
    }

    /**
     * Validates and extracts username from JWT token from Authorization header
     * Production-grade with specific error handling and logging
     * 
     * @param authHeader Authorization header value (e.g., "Bearer <token>")
     * @return TokenValidationResult with validation status and details
     */
    public TokenValidationResult validateAndExtractFromHeader(String authHeader) {
        // Validate header presence
        if (authHeader == null || authHeader.isEmpty()) {
            logger.warn("JWT validation failed: Missing Authorization header");
            return TokenValidationResult.missing("Authorization header is required");
        }

        // Extract Bearer token
        if (!authHeader.startsWith(BEARER_PREFIX)) {
            logger.warn("JWT validation failed: Invalid Authorization header format");
            return TokenValidationResult.invalid("Invalid Authorization header format. Expected 'Bearer <token>'");
        }

        String token = authHeader.substring(BEARER_PREFIX.length());
        return validateToken(token);
    }

    /**
     * Validates JWT token with comprehensive error handling
     * 
     * @param token JWT token string
     * @return TokenValidationResult with detailed status
     */
    public TokenValidationResult validateToken(String token) {
        try {
            // Parse and validate token
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            // Validate required claims
            validateRequiredClaims(claims);

            // Extract username
            String username = claims.getSubject();
            if (username == null || username.isEmpty()) {
                logger.error("JWT validation failed: Missing subject claim");
                return TokenValidationResult.invalid("Token missing subject claim");
            }

            logger.debug("JWT validated successfully for user: {}", username);
            return TokenValidationResult.valid(username, claims);

        } catch (ExpiredJwtException e) {
            logger.warn("JWT validation failed: Token has expired");
            return TokenValidationResult.expired("JWT token has expired");

        } catch (SignatureException e) {
            // Critical security event
            logger.error("JWT validation failed: Invalid signature - possible tampering attempt");
            return TokenValidationResult.invalid("Invalid token signature");

        } catch (MalformedJwtException e) {
            logger.warn("JWT validation failed: Malformed token - {}", e.getMessage());
            return TokenValidationResult.invalid("Malformed JWT token");

        } catch (UnsupportedJwtException e) {
            logger.error("JWT validation failed: Unsupported JWT format");
            return TokenValidationResult.invalid("Unsupported JWT format");

        } catch (JwtException e) {
            logger.warn("JWT validation failed: General JWT error - {}", e.getMessage());
            return TokenValidationResult.invalid("Invalid JWT token");

        } catch (IllegalArgumentException e) {
            logger.warn("JWT validation failed: Illegal argument - {}", e.getMessage());
            return TokenValidationResult.invalid("Invalid token format");

        } catch (Exception e) {
            logger.error("JWT validation failed: Unexpected error", e);
            return TokenValidationResult.invalid("Unexpected error during token validation");
        }
    }

    /**
     * Validates required claims in token
     * 
     * @param claims JWT claims
     * @throws JwtException if required claims are missing or invalid
     */
    private void validateRequiredClaims(Claims claims) {
        // Validate subject (username)
        if (claims.getSubject() == null) {
            throw new JwtException("Missing required 'sub' (subject) claim");
        }

        // Validate issuer
        String issuer = claims.getIssuer();
        if (issuer == null || !issuer.equals(expectedIssuer)) {
            logger.warn("JWT validation failed: Invalid issuer. Expected: {}, Got: {}", 
                    expectedIssuer, issuer);
            throw new JwtException("Invalid issuer claim");
        }

        // Validate not-before claim if present
        if (claims.getNotBefore() != null && 
            claims.getNotBefore().getTime() > System.currentTimeMillis()) {
            throw new JwtException("Token not yet valid (nbf claim)");
        }
    }

    /**
     * Gets username from token (without full validation)
     * Use when you already validated the token
     * 
     * @param token JWT token
     * @return username or null if token invalid
     */
    public String getUsernameFromToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return claims.getSubject();
        } catch (JwtException e) {
            logger.debug("Failed to extract username from token", e);
            return null;
        }
    }

    /**
     * Gets all claims from token
     * 
     * @param token JWT token
     * @return Claims or null if invalid
     */
    public Claims getClaimsFromToken(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (JwtException e) {
            logger.debug("Failed to extract claims from token", e);
            return null;
        }
    }

    /**
     * Extracts JTI (JWT ID) from token for blacklisting/revocation
     * 
     * @param token JWT token
     * @return JTI claim value or null if not present
     */
    public String getJTIFromToken(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            if (claims != null) {
                return claims.getId();
            }
        } catch (Exception e) {
            logger.debug("Failed to extract JTI from token", e);
        }
        return null;
    }

    /**
     * Token validation result object
     * Encapsulates validation status and details
     */
    public static class TokenValidationResult {
        public enum Status {
            VALID,           // Token is valid
            EXPIRED,         // Token expired
            INVALID,         // Token invalid or tampered
            MISSING,         // Token missing
            REVOKED          // Token blacklisted/revoked
        }

        private final Status status;
        private final String username;
        private final String error;
        private final Claims claims;

        private TokenValidationResult(Status status, String username, String error, Claims claims) {
            this.status = status;
            this.username = username;
            this.error = error;
            this.claims = claims;
        }

        public static TokenValidationResult valid(String username, Claims claims) {
            return new TokenValidationResult(Status.VALID, username, null, claims);
        }

        public static TokenValidationResult expired(String error) {
            return new TokenValidationResult(Status.EXPIRED, null, error, null);
        }

        public static TokenValidationResult invalid(String error) {
            return new TokenValidationResult(Status.INVALID, null, error, null);
        }

        public static TokenValidationResult missing(String error) {
            return new TokenValidationResult(Status.MISSING, null, error, null);
        }

        public static TokenValidationResult revoked(String error) {
            return new TokenValidationResult(Status.REVOKED, null, error, null);
        }

        public boolean isValid() {
            return status == Status.VALID;
        }

        public Status getStatus() {
            return status;
        }

        public String getUsername() {
            return username;
        }

        public String getError() {
            return error;
        }

        public Claims getClaims() {
            return claims;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> result = new HashMap<>();
            result.put("status", status.toString());
            result.put("valid", isValid());
            if (username != null) {
                result.put("username", username);
            }
            if (error != null) {
                result.put("error", error);
            }
            return result;
        }
    }
}
