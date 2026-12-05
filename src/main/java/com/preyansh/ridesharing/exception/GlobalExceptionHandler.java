package com.preyansh.ridesharing.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;

import com.preyansh.ridesharing.dto.ValidationErrorResponse;
import com.preyansh.ridesharing.dto.ErrorResponse;

import java.util.Map;
import java.util.stream.Collectors;

// Applies centralized exception handling across REST controllers.
// Exceptions handled here can be returned as structured HTTP responses.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handles request-body validation failures, such as @NotBlank,
    // @Email, or @Pattern constraints failing in a DTO.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request) {
        // Extracts field names and their corresponding validation messages.
        // If multiple errors occur for the same field, keeps the first message.
        Map<String, String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .collect(Collectors.toMap(
                        error -> error.getField(),
                        error -> error.getDefaultMessage(),
                        (message1, message2) -> message1
                ));
        // Creates a structured response containing the status, field errors,
        // timestamp, and request path.
        ValidationErrorResponse errorResponse = new ValidationErrorResponse(HttpStatus.BAD_REQUEST.value(), errors, request.getRequestURI());
        // Returns HTTP 400 Bad Request with the validation error details.
        return ResponseEntity
                .badRequest()
                .body(errorResponse);
    }

    // Handles attempts to create a user or resource that already exists.
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserAlreadyExistsException(UserAlreadyExistsException ex, HttpServletRequest request) {
        // Uses HTTP 409 Conflict and the exception's message.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), request.getRequestURI());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorResponse);
    }

    // Handles requests for users that cannot be found.
    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFoundException(UserNotFoundException ex, HttpServletRequest request) {
        // Returns HTTP 404 Not Found with the exception's message.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), request.getRequestURI());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    // Handles invalid arguments, such as a missing or blank name search parameter.
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleEmptyNameParameter(IllegalArgumentException ex, HttpServletRequest request) {
        // Returns HTTP 400 Bad Request with the exception's message.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.BAD_REQUEST.value(), ex.getMessage(), request.getRequestURI());
        return ResponseEntity
                .badRequest()
                .body(errorResponse);
    }

    // Handles database integrity violations.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrityViolationException(DataIntegrityViolationException ex, HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), "Database constraint violation", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

    // Handles requests for vehicles that cannot be found.
    @ExceptionHandler(VehicleNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleVehicleNotFoundException(VehicleNotFoundException ex, HttpServletRequest request) {
        // Returns HTTP 404 Not Found with the exception's message.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), request.getRequestURI());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    // Handles attempts to register a vehicle with an existing registration number.
    @ExceptionHandler(VehicleAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleVehicleAlreadyExistsException(VehicleAlreadyExistsException ex, HttpServletRequest request) {
        // Creates an error response with HTTP 409 Conflict.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), request.getRequestURI());
        // Returns the error response with HTTP 409 status.
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorResponse);
    }

    // Handles attempts to delete a vehicle that is assigned to a driver.
    @ExceptionHandler(VehicleInUseException.class)
    public ResponseEntity<ErrorResponse> handleVehicleInUseException(VehicleInUseException ex, HttpServletRequest request) {
        // Creates an error response with HTTP 409 Conflict.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), request.getRequestURI());
        // Returns the conflict response.
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorResponse);
    }

    // Handles attempts to assign a vehicle that already belongs to another driver.
    @ExceptionHandler(VehicleAlreadyAssignedException.class)
    public ResponseEntity<ErrorResponse> handleVehicleAlreadyAssignedException(
            VehicleAlreadyAssignedException ex,
            HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), request.getRequestURI());
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorResponse);
    }

    // Handles requests for rides that cannot be found.
    @ExceptionHandler(RideNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleRideNotFoundException(RideNotFoundException ex, HttpServletRequest request) {
        // Returns HTTP 404 Not Found with the exception's message.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), request.getRequestURI());
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    // Handles attempts to perform a ride operation that is not allowed under the ride's current status.
    @ExceptionHandler(InvalidRideStatusException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRideStatusException(InvalidRideStatusException ex, HttpServletRequest request) {
        // Creates a structured error response with HTTP 409 Conflict, the exception message, and the request path.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), request.getRequestURI());
        // Returns HTTP 409 Conflict because the requested operation conflicts with the ride's current state.
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorResponse);
    }

    // Handles requests for drivers that do not exist in the database.
    // Returns HTTP 404 Not Found with the exception message and request path.
    @ExceptionHandler(DriverNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDriverNotFoundException(DriverNotFoundException ex, HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.NOT_FOUND.value(), ex.getMessage(), request.getRequestURI());
        // Returns HTTP 404 Not Found with the structured error response.
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(errorResponse);
    }

    // Handles ride-acceptance requests when a driver is not available.
    // Returns HTTP 409 Conflict because the operation conflicts with the driver's current status.
    @ExceptionHandler(InvalidDriverStatusException.class)
    public ResponseEntity<ErrorResponse> handleInvalidDriverStatusException(InvalidDriverStatusException ex, HttpServletRequest request) {
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.CONFLICT.value(), ex.getMessage(), request.getRequestURI());
        // Returns HTTP 409 Conflict with the structured error response.
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(errorResponse);
    }

    // Handles login attempts with invalid credentials.
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCredentialsException(InvalidCredentialsException ex, HttpServletRequest request) {
        // Returns HTTP 401 Unauthorized without revealing which credential was incorrect.
        ErrorResponse errorResponse = new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), ex.getMessage(), request.getRequestURI());

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(errorResponse);
    }

    // Handles attempts to access resources without the required authorization.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(AccessDeniedException ex, HttpServletRequest request) {

        ErrorResponse errorResponse = new ErrorResponse(
                HttpStatus.FORBIDDEN.value(),
                "You are not authorized to access this resource",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(errorResponse);
    }
}