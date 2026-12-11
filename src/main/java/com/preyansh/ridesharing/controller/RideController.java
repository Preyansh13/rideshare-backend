package com.preyansh.ridesharing.controller;

import com.preyansh.ridesharing.dto.RideRequest;
import com.preyansh.ridesharing.dto.RideResponse;
import com.preyansh.ridesharing.model.RideStatus;
import com.preyansh.ridesharing.service.RideService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Handles HTTP requests related to rides.
@RestController
@RequestMapping("/api/rides")
public class RideController {

    // Provides the business logic for ride creation.
    private final RideService rideService;

    // Constructor injection supplies the ride service.
    public RideController(RideService rideService) {
        this.rideService = rideService;
    }

    // Retrieves all rides and returns HTTP 200 OK. Only ADMIN.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<RideResponse> getRides() {
        // Delegate ride retrieval to the service layer.
        return rideService.getRides();
    }

    // Retrieves a ride by its ID. Only the ride's rider, its assigned driver, or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isRideParticipant(#id)")
    @GetMapping("/{id}")
    public ResponseEntity<RideResponse> getRideById(@PathVariable Long id) {
        // Delegate ride retrieval to the service layer.
        RideResponse rideResponse = rideService.getRideById(id);
        // Return the retrieved ride details with a 200 status code.
        return ResponseEntity.ok(rideResponse);
    }

    // Retrieves all rides belonging to a specific rider. Only that rider or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isCurrentUser(#riderId)")
    @GetMapping("/rider/{riderId}")
    public List<RideResponse> getRidesByRiderId(@PathVariable Long riderId) {
        // Delegate ride retrieval to the service layer.
        return rideService.getRidesByRiderId(riderId);
    }

    // Retrieves all rides assigned to a specific driver. Only that driver or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isDriverOwner(#driverId)")
    @GetMapping("/driver/{driverId}")
    public List<RideResponse> getRidesByDriverId(@PathVariable Long driverId) {
        // Delegate driver-based ride retrieval to the service layer.
        return rideService.getRidesByDriverId(driverId);
    }

    // Retrieves rides matching the specified status. Only ADMIN (it spans all users).
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/status/{status}")
    public List<RideResponse> getRidesByStatus(@PathVariable RideStatus status) {
        // Delegate status-based retrieval to the service layer.
        return rideService.getRidesByStatus(status);
    }

    // Creates a ride from the request and returns HTTP 201 Created.
    // The rider is taken from the JWT inside the service.
    @PostMapping
    public ResponseEntity<RideResponse> createRide(@Valid @RequestBody RideRequest request) {
        // Delegate ride creation to the service layer.
        RideResponse createdRide = rideService.createRide(request);
        // Return the created ride details with a 201 status code.
        return ResponseEntity.status(HttpStatus.CREATED).body(createdRide);
    }

    // Cancels a ride by its ID. Only the rider who requested it, or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isRideRider(#id)")
    @PatchMapping("/{id}/cancel")
    public ResponseEntity<RideResponse> cancelRide(@PathVariable Long id) {
        // Delegate ride cancellation and status validation to the service layer.
        RideResponse cancelledRide = rideService.cancelRide(id);
        // Return the updated ride details with a 200 status code.
        return ResponseEntity.ok(cancelledRide);
    }

    // Starts a ride. Only the assigned driver, or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isAssignedDriver(#rideId)")
    @PatchMapping("/{rideId}/start")
    public ResponseEntity<RideResponse> startRide(@PathVariable Long rideId) {
        // The service validates the ride's status and moves it from ACCEPTED to IN_PROGRESS.
        RideResponse startedRide = rideService.startRide(rideId);
        // Return HTTP 200 OK with the updated RideResponse in the body.
        return ResponseEntity.ok(startedRide);
    }

    // Completes a ride. Only the assigned driver, or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isAssignedDriver(#rideId)")
    @PatchMapping("/{rideId}/complete")
    public ResponseEntity<RideResponse> completeRide(@PathVariable Long rideId) {
        // The service validates the status, completes the ride and frees the driver.
        RideResponse completedRide = rideService.completeRide(rideId);
        // Return HTTP 200 OK along with the updated ride details in the response body.
        return ResponseEntity.ok(completedRide);
    }
}