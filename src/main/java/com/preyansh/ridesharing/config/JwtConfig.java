package com.preyansh.ridesharing.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

// Configuration for generating and validating JWT tokens.
@Configuration
public class JwtConfig {

    // Reads the Base64-encoded JWT secret from application properties.
    @Value("${app.jwt.secret}")
    private String jwtSecret;

    // Creates the cryptographic key used to sign and verify JWT tokens.
    private SecretKey secretKey() {

        // Decode the Base64-encoded secret.
        byte[] decodedKey = Base64.getDecoder().decode(jwtSecret);

        // Create an HMAC-SHA256 secret key.
        return new SecretKeySpec(decodedKey, "HmacSHA256");
    }

    // Provides the JWT encoder used to generate signed tokens.
    @Bean
    public JwtEncoder jwtEncoder() {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey())
        );
    }

    // Provides the JWT decoder used to validate incoming tokens.
    @Bean
    public JwtDecoder jwtDecoder() {

        return NimbusJwtDecoder
                .withSecretKey(secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }
}