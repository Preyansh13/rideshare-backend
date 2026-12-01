package com.preyansh.ridesharing.dto;

// DTO used to return the JWT access token after successful authentication.
public class AuthResponse {

    // Stores the generated JWT access token.
    private String accessToken;

    // Specifies the token type returned to the client.
    private String tokenType;

    // No-argument constructor.
    public AuthResponse() {
    }

    // Constructor to initialize the authentication response.
    public AuthResponse(String accessToken, String tokenType) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
    }

    // Returns the JWT access token.
    public String getAccessToken() {
        return accessToken;
    }

    // Sets the JWT access token.
    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    // Returns the token type.
    public String getTokenType() {
        return tokenType;
    }

    // Sets the token type.
    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }
}
