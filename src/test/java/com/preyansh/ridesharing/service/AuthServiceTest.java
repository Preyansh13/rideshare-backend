package com.preyansh.ridesharing.service;

import com.preyansh.ridesharing.dto.RegisterRequest;
import com.preyansh.ridesharing.dto.UserResponse;
import com.preyansh.ridesharing.dto.AuthResponse;
import com.preyansh.ridesharing.dto.LoginRequest;
import com.preyansh.ridesharing.exception.InvalidCredentialsException;
import com.preyansh.ridesharing.exception.UserAlreadyExistsException;
import com.preyansh.ridesharing.model.Role;
import com.preyansh.ridesharing.model.User;
import com.preyansh.ridesharing.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    // REGISTER USER
    // Verifies successful registration, including email normalization,
    // password hashing, and automatic RIDER role assignment.
    @Test
    void registerUser_shouldRegisterUserSuccessfully() {

        RegisterRequest request = createRegisterRequest(
                "Preyansh Sharma",
                " PREYANSH@GMAIL.COM ",
                "9876543210",
                "password123"
        );

        // Indicate that the email and phone are not already registered.
        when(userRepository.findByEmail("preyansh@gmail.com"))
                .thenReturn(Optional.empty());

        when(userRepository.existsByPhone("9876543210"))
                .thenReturn(false);

        // Mock BCrypt encoding.
        when(passwordEncoder.encode("password123"))
                .thenReturn("hashedPassword");

        // Return the saved user with a generated ID.
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User savedUser = invocation.getArgument(0);
                    savedUser.setId(1L);
                    return savedUser;
                });

        // Register the user.
        UserResponse result = authService.registerUser(request);

        // Verify that the response contains the correct user details.
        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("Preyansh Sharma", result.getName());
        assertEquals("preyansh@gmail.com", result.getEmail());
        assertEquals("9876543210", result.getPhone());
        assertEquals(Role.RIDER, result.getRole());

        // Verify that the password was encoded before saving.
        verify(passwordEncoder).encode("password123");

        // Verify that the saved entity contains the encoded password.
        verify(userRepository).save(argThat(user ->
                "hashedPassword".equals(user.getPasswordHash())
                        && user.getRole() == Role.RIDER
        ));

        // Verify that the plain-text password is not returned.
        verify(userRepository).findByEmail("preyansh@gmail.com");
        verify(userRepository).existsByPhone("9876543210");
    }

    // Verifies that registration is rejected when the email already exists.
    @Test
    void registerUser_shouldThrowExceptionWhenEmailAlreadyExists() {

        RegisterRequest request = createRegisterRequest(
                "Preyansh Sharma",
                "preyansh@gmail.com",
                "9876543210",
                "password123"
        );

        User existingUser = new User();

        // Indicate that the email is already registered.
        when(userRepository.findByEmail("preyansh@gmail.com"))
                .thenReturn(Optional.of(existingUser));

        // Verify that the duplicate-user exception is thrown.
        assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.registerUser(request)
        );

        // No password encoding or saving should happen.
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any(User.class));
        verify(userRepository, never()).existsByPhone(any());
    }

    // Verifies that registration is rejected when the phone number already exists.
    @Test
    void registerUser_shouldThrowExceptionWhenPhoneAlreadyExists() {

        RegisterRequest request = createRegisterRequest(
                "Preyansh Sharma",
                "preyansh@gmail.com",
                "9876543210",
                "password123"
        );

        // Indicate that the email is available.
        when(userRepository.findByEmail("preyansh@gmail.com"))
                .thenReturn(Optional.empty());

        // Indicate that the phone number is already registered.
        when(userRepository.existsByPhone("9876543210"))
                .thenReturn(true);

        // Verify that the duplicate-user exception is thrown.
        assertThrows(
                UserAlreadyExistsException.class,
                () -> authService.registerUser(request)
        );

        // No password encoding or saving should happen.
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any(User.class));
    }

    // LOGIN USER
    // Verifies successful login, including email normalization,
    // password verification, and JWT generation.
    @Test
    void loginUser_shouldLoginSuccessfully() {

        LoginRequest request = new LoginRequest();
        request.setEmail(" PREYANSH@GMAIL.COM ");
        request.setPassword("password123");

        User user = new User();
        user.setId(1L);
        user.setName("Preyansh Sharma");
        user.setEmail("preyansh@gmail.com");
        user.setPasswordHash("hashedPassword");
        user.setRole(Role.RIDER);

        // Return the user for the normalized email.
        when(userRepository.findByEmail("preyansh@gmail.com"))
                .thenReturn(Optional.of(user));

        // Verify that the submitted password matches the stored hash.
        when(passwordEncoder.matches("password123", "hashedPassword"))
                .thenReturn(true);

        // Mock JWT generation.
        when(jwtService.generateToken(user))
                .thenReturn("mock-jwt-token");

        // Perform login.
        AuthResponse response = authService.loginUser(request);

        // Verify the returned authentication response.
        assertNotNull(response);
        assertEquals("mock-jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());

        // Verify password checking and token generation.
        verify(passwordEncoder).matches("password123", "hashedPassword");
        verify(jwtService).generateToken(user);
    }

    // Verifies that login fails when the email is not registered.
    @Test
    void loginUser_shouldThrowExceptionWhenEmailDoesNotExist() {

        LoginRequest request = new LoginRequest();
        request.setEmail("unknown@gmail.com");
        request.setPassword("password123");

        // Indicate that no user exists with this email.
        when(userRepository.findByEmail("unknown@gmail.com"))
                .thenReturn(Optional.empty());

        // Verify that the authentication exception is thrown.
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.loginUser(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());

        // Password verification and token generation must not happen.
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    // Verifies that login fails when the submitted password is incorrect.
    @Test
    void loginUser_shouldThrowExceptionWhenPasswordIsIncorrect() {

        LoginRequest request = new LoginRequest();
        request.setEmail("preyansh@gmail.com");
        request.setPassword("wrongPassword");

        User user = new User();
        user.setId(1L);
        user.setEmail("preyansh@gmail.com");
        user.setPasswordHash("hashedPassword");
        user.setRole(Role.RIDER);

        // Return the existing user.
        when(userRepository.findByEmail("preyansh@gmail.com"))
                .thenReturn(Optional.of(user));

        // Indicate that the password does not match.
        when(passwordEncoder.matches("wrongPassword", "hashedPassword"))
                .thenReturn(false);

        // Verify that authentication is rejected.
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.loginUser(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());

        // No JWT should be generated for an invalid password.
        verify(jwtService, never()).generateToken(any(User.class));
    }

    // Verifies that legacy users without a password hash cannot log in.
    @Test
    void loginUser_shouldThrowExceptionWhenPasswordHashIsNull() {

        LoginRequest request = new LoginRequest();
        request.setEmail("legacy@gmail.com");
        request.setPassword("password123");

        User user = new User();
        user.setId(1L);
        user.setEmail("legacy@gmail.com");
        user.setPasswordHash(null);
        user.setRole(Role.RIDER);

        // Return a user whose password hash is null.
        when(userRepository.findByEmail("legacy@gmail.com"))
                .thenReturn(Optional.of(user));

        // Verify that authentication is rejected.
        InvalidCredentialsException exception = assertThrows(
                InvalidCredentialsException.class,
                () -> authService.loginUser(request)
        );

        assertEquals("Invalid email or password", exception.getMessage());

        // Password matching and JWT generation must not happen.
        verifyNoInteractions(passwordEncoder, jwtService);
    }

    // HELPER METHODS
    // Creates a RegisterRequest DTO with the supplied test data.
    private RegisterRequest createRegisterRequest(
            String name,
            String email,
            String phone,
            String password
    ) {
        RegisterRequest request = new RegisterRequest();
        request.setName(name);
        request.setEmail(email);
        request.setPhone(phone);
        request.setPassword(password);
        return request;
    }
}