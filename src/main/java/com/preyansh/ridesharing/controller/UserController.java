package com.preyansh.ridesharing.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.preyansh.ridesharing.service.UserService;
import com.preyansh.ridesharing.dto.UserRequest;
import com.preyansh.ridesharing.dto.UserResponse;
import com.preyansh.ridesharing.dto.UserPatchRequest;

// Handles HTTP requests related to users.
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    // Constructor injection.
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // GET /api/users
    // Only ADMIN can retrieve the complete paginated user list.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public Page<UserResponse> getUsers(Pageable pageable) {
        return userService.getUsers(pageable);
    }

    // GET /api/users/{id}
    // Users can access their own profile through service-level ownership checks.
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        UserResponse userResponse = userService.getUserById(id);
        return ResponseEntity.ok(userResponse);
    }

    // POST /api/users
    // Only ADMIN can create users through this legacy endpoint.
    // Normal user registration should use POST /api/auth/register.
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UserResponse> createUser(
            @Valid @RequestBody UserRequest userRequest) {

        UserResponse savedUser = userService.createUser(userRequest);

        return ResponseEntity.status(201).body(savedUser);
    }

    // PUT /api/users/{id}
    // Ownership is verified by UserService.
    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserRequest updatedUserRequest) {

        UserResponse updatedUser =
                userService.updateUser(id, updatedUserRequest);

        return ResponseEntity.ok(updatedUser);
    }

    // DELETE /api/users/{id}
    // Ownership is verified by UserService.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    // PATCH /api/users/{id}
    // Ownership is verified by UserService.
    @PatchMapping("/{id}")
    public ResponseEntity<UserResponse> patchUser(
            @PathVariable Long id,
            @Valid @RequestBody UserPatchRequest request) {

        UserResponse updatedUser = userService.patchUser(id, request);
        return ResponseEntity.ok(updatedUser);
    }

    // GET /api/users/search/name?name=...
    // Only ADMIN can search across user accounts.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/search/name")
    public ResponseEntity<List<UserResponse>> searchUsersByName(
            @RequestParam(required = false) String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Name search parameter cannot be empty");
        }

        return ResponseEntity.ok(userService.searchUsersByName(name));
    }

    // GET /api/users/search/email?email=...
    // Only ADMIN can search across user accounts.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/search/email")
    public ResponseEntity<List<UserResponse>> searchUsersByEmail(
            @RequestParam(required = false) String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email search parameter cannot be empty");
        }

        return ResponseEntity.ok(userService.searchUsersByEmail(email));
    }
}
