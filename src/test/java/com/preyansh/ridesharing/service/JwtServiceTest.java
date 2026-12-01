package com.preyansh.ridesharing.service;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.preyansh.ridesharing.model.Role;
import com.preyansh.ridesharing.model.User;

import static org.junit.jupiter.api.Assertions.*;

// Unit tests for JWT token generation and validation.
class JwtServiceTest {

    private JwtService jwtService;
    private JwtDecoder jwtDecoder;

    // Initializes the JWT encoder, decoder, and service before each test.
    @BeforeEach
    void setUp() {

        // Create a test-only 256-bit secret key.
        byte[] secretBytes = Base64.getDecoder().decode(
                "VGhpc0lzQVRlc3RTZWNyZXRLZXlGb3JKV1RTaWduaW5nIQ=="
        );

        SecretKey secretKey = new SecretKeySpec(secretBytes, "HmacSHA256");

        // Configure the JWT encoder using the test secret.
        JwtEncoder jwtEncoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey)
        );

        // Configure the JWT decoder using the same test secret.
        jwtDecoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Initialize the JWT service.
        jwtService = new JwtService(jwtEncoder);

        // Set the token expiration to one hour for testing.
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 3600000L);
    }

    // Verifies that a valid JWT is generated for a user.
    @Test
    void generateToken_shouldGenerateValidJwt() {

        // Arrange: prepare a user.
        User user = new User();
        user.setId(1L);
        user.setEmail("preyansh@example.com");
        user.setRole(Role.RIDER);

        // Act: generate a JWT.
        String token = jwtService.generateToken(user);

        // Assert: verify that a token was generated.
        assertNotNull(token);
        assertFalse(token.isBlank());

        // Decode the token and verify its signature.
        Jwt decodedToken = jwtDecoder.decode(token);

        assertNotNull(decodedToken);
    }

    // Verifies that the JWT contains the correct user information.
    @Test
    void generateToken_shouldContainCorrectUserClaims() {

        // Arrange: prepare a user.
        User user = new User();
        user.setId(1L);
        user.setEmail("preyansh@example.com");
        user.setRole(Role.RIDER);

        // Act: generate and decode the JWT.
        String token = jwtService.generateToken(user);
        Jwt decodedToken = jwtDecoder.decode(token);

        // Assert: verify the token claims.
        assertEquals("https://ridesharing-api", decodedToken.getIssuer().toString());
        assertEquals("preyansh@example.com", decodedToken.getSubject());
        assertEquals(1L, ((Number) decodedToken.getClaim("userId")).longValue());
        assertEquals("RIDER", decodedToken.getClaimAsString("role"));
    }

    // Verifies that the JWT has the configured expiration time.
    @Test
    void generateToken_shouldSetCorrectExpirationTime() {

        // Arrange: prepare a user.
        User user = new User();
        user.setId(1L);
        user.setEmail("preyansh@example.com");
        user.setRole(Role.RIDER);

        // Act: generate and decode the JWT.
        String token = jwtService.generateToken(user);
        Jwt decodedToken = jwtDecoder.decode(token);

        // Assert: verify that the token expires after one hour.
        assertNotNull(decodedToken.getIssuedAt());
        assertNotNull(decodedToken.getExpiresAt());

        long expirationSeconds = decodedToken.getExpiresAt().getEpochSecond()
                - decodedToken.getIssuedAt().getEpochSecond();

        assertEquals(3600L, expirationSeconds);
    }
}
