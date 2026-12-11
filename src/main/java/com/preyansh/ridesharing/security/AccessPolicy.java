package com.preyansh.ridesharing.security;

import com.preyansh.ridesharing.repository.DriverRepository;
import com.preyansh.ridesharing.repository.RideRepository;
import com.preyansh.ridesharing.repository.VehicleRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

// Ownership rules used from @PreAuthorize expressions, e.g.
// @PreAuthorize("hasRole('ADMIN') or @access.isRideRider(#id)").
//
// Ownership is verified against the database, not the JWT "role" claim,
// because a token's role goes stale when a user is promoted to DRIVER.
//
// If the target resource does not exist, the check returns true so the
// service can answer with a proper 404 instead of a misleading 403.
@Component("access")
public class AccessPolicy {

    private final RideRepository rideRepository;
    private final DriverRepository driverRepository;
    private final VehicleRepository vehicleRepository;

    public AccessPolicy(
            RideRepository rideRepository,
            DriverRepository driverRepository,
            VehicleRepository vehicleRepository) {
        this.rideRepository = rideRepository;
        this.driverRepository = driverRepository;
        this.vehicleRepository = vehicleRepository;
    }

    // True when the given user ID is the authenticated user's own ID.
    public boolean isCurrentUser(Long userId) {
        Long currentUserId = currentUserId();
        return currentUserId != null && currentUserId.equals(userId);
    }

    // True when the authenticated user is the rider who requested the ride.
    public boolean isRideRider(Long rideId) {
        if (!rideRepository.existsById(rideId)) {
            return true;
        }
        Long userId = currentUserId();
        return userId != null
                && rideRepository.existsByIdAndRider_Id(rideId, userId);
    }

    // True when the authenticated user is the driver assigned to the ride.
    public boolean isAssignedDriver(Long rideId) {
        if (!rideRepository.existsById(rideId)) {
            return true;
        }
        Long userId = currentUserId();
        return userId != null
                && rideRepository.existsByIdAndDriver_User_Id(rideId, userId);
    }

    // True when the authenticated user is the rider or the assigned driver.
    public boolean isRideParticipant(Long rideId) {
        if (!rideRepository.existsById(rideId)) {
            return true;
        }
        Long userId = currentUserId();
        return userId != null
                && (rideRepository.existsByIdAndRider_Id(rideId, userId)
                || rideRepository.existsByIdAndDriver_User_Id(rideId, userId));
    }

    // True when the driver profile belongs to the authenticated user.
    public boolean isDriverOwner(Long driverId) {
        if (!driverRepository.existsById(driverId)) {
            return true;
        }
        Long userId = currentUserId();
        return userId != null
                && driverRepository.existsByIdAndUser_Id(driverId, userId);
    }

    // True when the vehicle is assigned to a driver who is the authenticated user.
    // A vehicle that is not assigned to any driver has no owner yet,
    // so only an ADMIN can manage it.
    public boolean isVehicleDriver(Long vehicleId) {
        if (!vehicleRepository.existsById(vehicleId)) {
            return true;
        }
        Long userId = currentUserId();
        return userId != null
                && driverRepository.existsByVehicle_IdAndUser_Id(vehicleId, userId);
    }

    // Reads the userId claim from the authenticated JWT, or null if absent.
    private Long currentUserId() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            return null;
        }

        Object claim = jwtAuthentication.getToken().getClaim("userId");

        return claim instanceof Number number ? number.longValue() : null;
    }
}