package com.preyansh.ridesharing.security;

import com.preyansh.ridesharing.repository.DriverRepository;
import com.preyansh.ridesharing.repository.RideRepository;
import com.preyansh.ridesharing.repository.VehicleRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccessPolicyTest {

    @Mock
    private RideRepository rideRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @InjectMocks
    private AccessPolicy accessPolicy;

    // Every test starts authenticated as user 1.
    @BeforeEach
    void setUp() {
        authenticateAs(1L);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // isCurrentUser

    @Test
    void isCurrentUser_shouldReturnTrue_whenIdsMatch() {
        assertTrue(accessPolicy.isCurrentUser(1L));
    }

    @Test
    void isCurrentUser_shouldReturnFalse_whenIdsDiffer() {
        assertFalse(accessPolicy.isCurrentUser(2L));
    }

    @Test
    void isCurrentUser_shouldReturnFalse_whenRequestedIdIsNull() {
        assertFalse(accessPolicy.isCurrentUser(null));
    }

    @Test
    void isCurrentUser_shouldReturnFalse_whenNotAuthenticated() {
        SecurityContextHolder.clearContext();

        assertFalse(accessPolicy.isCurrentUser(1L));
    }

    // isRideRider

    @Test
    void isRideRider_shouldReturnTrue_whenUserIsTheRider() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndRider_Id(8L, 1L)).thenReturn(true);

        assertTrue(accessPolicy.isRideRider(8L));
    }

    @Test
    void isRideRider_shouldReturnFalse_whenUserIsNotTheRider() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndRider_Id(8L, 1L)).thenReturn(false);

        assertFalse(accessPolicy.isRideRider(8L));
    }

    @Test
    void isRideRider_shouldReturnTrue_whenRideDoesNotExist() {
        when(rideRepository.existsById(8L)).thenReturn(false);

        // Lets the service answer with a 404 instead of a 403.
        assertTrue(accessPolicy.isRideRider(8L));
        verify(rideRepository, never()).existsByIdAndRider_Id(any(), any());
    }

    @Test
    void isRideRider_shouldReturnFalse_whenNotAuthenticated() {
        SecurityContextHolder.clearContext();
        when(rideRepository.existsById(8L)).thenReturn(true);

        assertFalse(accessPolicy.isRideRider(8L));
    }

    // isAssignedDriver

    @Test
    void isAssignedDriver_shouldReturnTrue_whenUserIsTheAssignedDriver() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndDriver_User_Id(8L, 1L)).thenReturn(true);

        assertTrue(accessPolicy.isAssignedDriver(8L));
    }

    @Test
    void isAssignedDriver_shouldReturnFalse_whenUserIsNotTheAssignedDriver() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndDriver_User_Id(8L, 1L)).thenReturn(false);

        assertFalse(accessPolicy.isAssignedDriver(8L));
    }

    @Test
    void isAssignedDriver_shouldReturnTrue_whenRideDoesNotExist() {
        when(rideRepository.existsById(8L)).thenReturn(false);

        assertTrue(accessPolicy.isAssignedDriver(8L));
    }

    // isRideParticipant

    @Test
    void isRideParticipant_shouldReturnTrue_whenUserIsTheRider() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndRider_Id(8L, 1L)).thenReturn(true);

        assertTrue(accessPolicy.isRideParticipant(8L));
    }

    @Test
    void isRideParticipant_shouldReturnTrue_whenUserIsTheAssignedDriver() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndRider_Id(8L, 1L)).thenReturn(false);
        when(rideRepository.existsByIdAndDriver_User_Id(8L, 1L)).thenReturn(true);

        assertTrue(accessPolicy.isRideParticipant(8L));
    }

    @Test
    void isRideParticipant_shouldReturnFalse_whenUserIsNeither() {
        when(rideRepository.existsById(8L)).thenReturn(true);
        when(rideRepository.existsByIdAndRider_Id(8L, 1L)).thenReturn(false);
        when(rideRepository.existsByIdAndDriver_User_Id(8L, 1L)).thenReturn(false);

        assertFalse(accessPolicy.isRideParticipant(8L));
    }

    @Test
    void isRideParticipant_shouldReturnTrue_whenRideDoesNotExist() {
        when(rideRepository.existsById(8L)).thenReturn(false);

        assertTrue(accessPolicy.isRideParticipant(8L));
    }

    // isDriverOwner

    @Test
    void isDriverOwner_shouldReturnTrue_whenDriverBelongsToUser() {
        when(driverRepository.existsById(5L)).thenReturn(true);
        when(driverRepository.existsByIdAndUser_Id(5L, 1L)).thenReturn(true);

        assertTrue(accessPolicy.isDriverOwner(5L));
    }

    @Test
    void isDriverOwner_shouldReturnFalse_whenDriverBelongsToAnotherUser() {
        when(driverRepository.existsById(5L)).thenReturn(true);
        when(driverRepository.existsByIdAndUser_Id(5L, 1L)).thenReturn(false);

        assertFalse(accessPolicy.isDriverOwner(5L));
    }

    @Test
    void isDriverOwner_shouldReturnTrue_whenDriverDoesNotExist() {
        when(driverRepository.existsById(5L)).thenReturn(false);

        assertTrue(accessPolicy.isDriverOwner(5L));
    }

    // isVehicleDriver

    @Test
    void isVehicleDriver_shouldReturnTrue_whenVehicleIsAssignedToUsersDriver() {
        when(vehicleRepository.existsById(3L)).thenReturn(true);
        when(driverRepository.existsByVehicle_IdAndUser_Id(3L, 1L)).thenReturn(true);

        assertTrue(accessPolicy.isVehicleDriver(3L));
    }

    @Test
    void isVehicleDriver_shouldReturnFalse_whenVehicleIsNotAssignedToUser() {
        when(vehicleRepository.existsById(3L)).thenReturn(true);
        when(driverRepository.existsByVehicle_IdAndUser_Id(3L, 1L)).thenReturn(false);

        assertFalse(accessPolicy.isVehicleDriver(3L));
    }

    @Test
    void isVehicleDriver_shouldReturnTrue_whenVehicleDoesNotExist() {
        when(vehicleRepository.existsById(3L)).thenReturn(false);

        assertTrue(accessPolicy.isVehicleDriver(3L));
    }

    // Sets up authentication using a JWT containing the specified user ID.
    private void authenticateAs(Long userId) {

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("userId", userId)
                .build();

        SecurityContextHolder.getContext()
                .setAuthentication(new JwtAuthenticationToken(jwt));
    }
}