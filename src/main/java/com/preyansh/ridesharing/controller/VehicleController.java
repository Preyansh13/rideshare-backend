package com.preyansh.ridesharing.controller;

import com.preyansh.ridesharing.dto.VehicleRequest;
import com.preyansh.ridesharing.dto.VehicleResponse;
import com.preyansh.ridesharing.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Exposes REST endpoints for vehicle management.
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    // Injects the vehicle service.
    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    // Retrieves all vehicles. Only ADMIN.
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<VehicleResponse>> getVehicles() {
        return ResponseEntity.ok(vehicleService.getVehicles());
    }

    // Retrieves a vehicle by ID. Only the driver the vehicle is assigned to, or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isVehicleDriver(#id)")
    @GetMapping("/{id}")
    public ResponseEntity<VehicleResponse> getVehicleById(@PathVariable Long id) {
        return ResponseEntity.ok(vehicleService.getVehicleById(id));
    }

    // Creates a vehicle and returns HTTP 201. Any authenticated user may register a vehicle.
    @PostMapping
    public ResponseEntity<VehicleResponse> createVehicle(@Valid @RequestBody VehicleRequest request) {
        VehicleResponse response = vehicleService.createVehicle(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Replaces a vehicle's editable fields. Only the assigned driver or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isVehicleDriver(#id)")
    @PutMapping("/{id}")
    public ResponseEntity<VehicleResponse> updateVehicle(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.ok(vehicleService.updateVehicle(id, request));
    }

    // Deletes a vehicle and returns HTTP 204. Only the assigned driver or an ADMIN.
    @PreAuthorize("hasRole('ADMIN') or @access.isVehicleDriver(#id)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long id) {
        vehicleService.deleteVehicle(id);
        return ResponseEntity.noContent().build();
    }
}