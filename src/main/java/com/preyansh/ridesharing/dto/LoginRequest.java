package com.preyansh.ridesharing.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

// DTO used to receive and validate user credentials during login.
public class LoginRequest {

    // Ensures the email is provided and follows a valid email format.
    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    private String email;

    // Ensures the password is provided.
    @NotBlank(message = "Password is required")
    private String password;

    // No-argument constructor, useful for mapping incoming JSON to this DTO.
    public LoginRequest() {
    }

    // Returns the user's email address.
    public String getEmail() {
        return email;
    }

    // Sets the user's email address.
    public void setEmail(String email) {
        this.email = email;
    }

    // Returns the user's password.
    public String getPassword() {
        return password;
    }

    // Sets the user's password.
    public void setPassword(String password) {
        this.password = password;
    }
}
