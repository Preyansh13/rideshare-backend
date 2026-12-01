package com.preyansh.ridesharing.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import com.preyansh.ridesharing.model.User;

// Service responsible for generating JWT access tokens.
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;

    // Token expiration time in milliseconds.
    @Value("${app.jwt.expiration}")
    private long jwtExpiration;

    // Constructor injection for the JWT encoder.
    public JwtService(JwtEncoder jwtEncoder) {
        this.jwtEncoder = jwtEncoder;
    }

    // Generates a signed JWT access token for the authenticated user.
    public String generateToken(User user) {

        // Capture the current timestamp.
        Instant now = Instant.now();

        // Define the claims stored inside the JWT.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("https://ridesharing-api")
                .issuedAt(now)
                .expiresAt(now.plus(jwtExpiration, ChronoUnit.MILLIS))
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .build();

        // Configure the HMAC-SHA256 signing algorithm.
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        // Generate and return the signed JWT.
        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }
}
