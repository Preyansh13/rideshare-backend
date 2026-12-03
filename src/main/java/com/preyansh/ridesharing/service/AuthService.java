package com.preyansh.ridesharing.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.preyansh.ridesharing.dto.AuthResponse;
import com.preyansh.ridesharing.dto.LoginRequest;
import com.preyansh.ridesharing.dto.RegisterRequest;
import com.preyansh.ridesharing.dto.UserResponse;
import com.preyansh.ridesharing.exception.InvalidCredentialsException;
import com.preyansh.ridesharing.exception.UserAlreadyExistsException;
import com.preyansh.ridesharing.model.Role;
import com.preyansh.ridesharing.model.User;
import com.preyansh.ridesharing.repository.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    // Constructor injection for repository, password encoder, and JWT service.
    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // Registers a new user and stores the BCrypt-hashed password.
    public UserResponse registerUser(RegisterRequest registerRequest) {

        // Normalize the email to avoid duplicate accounts with different casing.
        String email = registerRequest.getEmail().trim().toLowerCase(Locale.ROOT);

        // Check whether the email is already registered.
        if (userRepository.findByEmail(email).isPresent()) {
            throw new UserAlreadyExistsException("User with this email already exists");
        }

        // Check whether the phone number is already registered.
        if (userRepository.existsByPhone(registerRequest.getPhone())) {
            throw new UserAlreadyExistsException("User with this phone already exists");
        }

        // Create a new user entity.
        User user = new User();
        user.setName(registerRequest.getName());
        user.setEmail(email);
        user.setPhone(registerRequest.getPhone());

        // Public registration always assigns the RIDER role.
        user.setRole(Role.RIDER);

        // Hash the password before storing it in the database.
        user.setPasswordHash(passwordEncoder.encode(registerRequest.getPassword()));

        // Save the registered user.
        User savedUser = userRepository.save(user);

        // Create a response DTO without exposing the password hash.
        UserResponse response = new UserResponse();
        response.setId(savedUser.getId());
        response.setName(savedUser.getName());
        response.setEmail(savedUser.getEmail());
        response.setPhone(savedUser.getPhone());
        response.setRole(savedUser.getRole());

        return response;
    }

    // Authenticates a user and returns a JWT access token.
    public AuthResponse loginUser(LoginRequest loginRequest) {

        // Normalize the email before looking up the user.
        String email = loginRequest.getEmail().trim().toLowerCase(Locale.ROOT);

        // Find the user using the normalized email.
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new InvalidCredentialsException("Invalid email or password"));

        // Reject users without a stored password hash (e.g. legacy accounts).
        // Also reject incorrect passwords using the same generic error message.
        if (user.getPasswordHash() == null
                || !passwordEncoder.matches(loginRequest.getPassword(), user.getPasswordHash())) {

            throw new InvalidCredentialsException("Invalid email or password");
        }

        // Generate a signed JWT for the authenticated user.
        String token = jwtService.generateToken(user);

        // Return the JWT and its authentication scheme.
        return new AuthResponse(token, "Bearer");
    }
}
