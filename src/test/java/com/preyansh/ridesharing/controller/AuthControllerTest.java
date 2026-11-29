package com.preyansh.ridesharing.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.preyansh.ridesharing.dto.RegisterRequest;
import com.preyansh.ridesharing.dto.UserResponse;
import com.preyansh.ridesharing.model.Role;
import com.preyansh.ridesharing.service.AuthService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Loads only the AuthController and the MVC-related components.
@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Replaces the real AuthService with a Mockito mock.
    @MockitoBean
    private AuthService authService;

    // Creates JSON for request bodies and parses JSON responses.
    private final ObjectMapper objectMapper = new ObjectMapper();

    // REGISTER USER
    // Verifies successful registration and confirms that HTTP 201 is returned.
    @Test
    void registerUser_shouldRegisterUserSuccessfully() throws Exception {

        // Arrange: prepare a valid registration request.
        RegisterRequest request = new RegisterRequest();
        request.setName("Preyansh Sharma");
        request.setEmail("preyansh@example.com");
        request.setPhone("9876543210");
        request.setPassword("password123");

        // Prepare the response returned by the authentication service.
        UserResponse response = new UserResponse();
        response.setId(1L);
        response.setName("Preyansh Sharma");
        response.setEmail("preyansh@example.com");
        response.setPhone("9876543210");
        response.setRole(Role.RIDER);

        when(authService.registerUser(any(RegisterRequest.class)))
                .thenReturn(response);

        // Act and Assert: submit the registration request and verify the response.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Preyansh Sharma"))
                .andExpect(jsonPath("$.email").value("preyansh@example.com"))
                .andExpect(jsonPath("$.phone").value("9876543210"))
                .andExpect(jsonPath("$.role").value("RIDER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        // Verify that the registration service was called.
        verify(authService).registerUser(any(RegisterRequest.class));
    }

    // Verifies that registration is rejected when the request contains invalid data.
    @Test
    void registerUser_shouldReturnBadRequestWhenRequestIsInvalid() throws Exception {

        // Arrange: prepare a request with an invalid email, phone, and password.
        RegisterRequest request = new RegisterRequest();
        request.setName("Preyansh Sharma");
        request.setEmail("invalid-email");
        request.setPhone("12345");
        request.setPassword("123");

        // Act and Assert: submit the invalid request and expect HTTP 400.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        // Verify that invalid data never reaches the service.
        verifyNoInteractions(authService);
    }
}
