package com.preyansh.ridesharing.exception;

// Thrown when a user provides an invalid email or password during login.
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}
