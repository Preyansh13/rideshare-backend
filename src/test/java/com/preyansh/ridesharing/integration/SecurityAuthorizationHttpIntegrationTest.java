package com.preyansh.ridesharing.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.preyansh.ridesharing.dto.DriverRequest;
import com.preyansh.ridesharing.model.*;
import com.preyansh.ridesharing.repository.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Verifies the real security wiring (SecurityConfig + @PreAuthorize + AccessPolicy)
// against PostgreSQL, including the V3 migration that allows the ADMIN role.
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SecurityAuthorizationHttpIntegrationTest {

    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("rideshare_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    // Produces unique emails, phones, registration numbers and licences per test.
    private static final AtomicLong COUNTER = new AtomicLong(1);

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private DriverRepository driverRepository;

    @Autowired
    private RideRepository rideRepository;

    @Autowired
    private RideOfferRepository rideOfferRepository;

    @Test
    void requestWithoutToken_shouldReturn401() throws Exception {

        mockMvc.perform(get("/api/rides"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminRole_shouldBePersisted_afterV3Migration() {

        User admin = createUser("admin", Role.ADMIN);

        User saved = userRepository.findById(admin.getId()).orElseThrow();

        assertThat(saved.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void listAllRides_shouldBeForbiddenForRider_andAllowedForAdmin() throws Exception {

        User rider = createUser("rider", Role.RIDER);
        User admin = createUser("admin", Role.ADMIN);

        mockMvc.perform(get("/api/rides")
                        .with(authenticatedAs(rider.getId(), "RIDER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/rides")
                        .with(authenticatedAs(admin.getId(), "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void cancelRide_shouldBeForbiddenForAnotherRider_andAllowedForOwner() throws Exception {

        User owner = createUser("owner", Role.RIDER);
        User stranger = createUser("stranger", Role.RIDER);
        Ride ride = createRide(owner, null, RideStatus.REQUESTED);

        mockMvc.perform(patch("/api/rides/{id}/cancel", ride.getId())
                        .with(authenticatedAs(stranger.getId(), "RIDER")))
                .andExpect(status().isForbidden());

        // The forbidden request must not have changed anything.
        assertThat(rideRepository.findById(ride.getId()).orElseThrow().getStatus())
                .isEqualTo(RideStatus.REQUESTED);

        mockMvc.perform(patch("/api/rides/{id}/cancel", ride.getId())
                        .with(authenticatedAs(owner.getId(), "RIDER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void startRide_shouldBeForbiddenForOtherDriver_andAllowedForAssignedDriver() throws Exception {

        User rider = createUser("rider", Role.RIDER);
        Driver assignedDriver = createDriver(createUser("driver", Role.DRIVER));
        Driver otherDriver = createDriver(createUser("driver", Role.DRIVER));
        Ride ride = createRide(rider, assignedDriver, RideStatus.ACCEPTED);

        mockMvc.perform(patch("/api/rides/{id}/start", ride.getId())
                        .with(authenticatedAs(otherDriver.getUser().getId(), "DRIVER")))
                .andExpect(status().isForbidden());

        assertThat(rideRepository.findById(ride.getId()).orElseThrow().getStatus())
                .isEqualTo(RideStatus.ACCEPTED);

        mockMvc.perform(patch("/api/rides/{id}/start", ride.getId())
                        .with(authenticatedAs(assignedDriver.getUser().getId(), "DRIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void registerDriver_shouldBeForbiddenForAnotherUser() throws Exception {

        User attacker = createUser("attacker", Role.RIDER);
        User victim = createUser("victim", Role.RIDER);
        Vehicle vehicle = createVehicle();

        DriverRequest request = new DriverRequest();
        request.setUserId(victim.getId());
        request.setLicenseNumber("LIC-" + COUNTER.incrementAndGet());
        request.setVehicleId(vehicle.getId());

        mockMvc.perform(post("/api/drivers")
                        .with(authenticatedAs(attacker.getId(), "RIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        // The victim must not have been promoted.
        assertThat(userRepository.findById(victim.getId()).orElseThrow().getRole())
                .isEqualTo(Role.RIDER);
    }

    @Test
    void registerDriver_shouldBeAllowedForTheUserThemselves() throws Exception {

        User user = createUser("self", Role.RIDER);
        Vehicle vehicle = createVehicle();

        DriverRequest request = new DriverRequest();
        request.setUserId(user.getId());
        request.setLicenseNumber("LIC-" + COUNTER.incrementAndGet());
        request.setVehicleId(vehicle.getId());

        mockMvc.perform(post("/api/drivers")
                        .with(authenticatedAs(user.getId(), "RIDER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(user.getId()));
    }

    @Test
    void acceptOffer_shouldBeForbiddenForAnotherDriver_andAllowedForAddressedDriver() throws Exception {

        User rider = createUser("rider", Role.RIDER);
        Driver addressedDriver = createDriver(createUser("driver", Role.DRIVER));
        Driver otherDriver = createDriver(createUser("driver", Role.DRIVER));
        Ride ride = createRide(rider, null, RideStatus.REQUESTED);

        RideOffer offer = new RideOffer();
        offer.setRide(ride);
        offer.setDriver(addressedDriver);
        offer.setStatus(RideOfferStatus.PENDING);
        rideOfferRepository.saveAndFlush(offer);

        mockMvc.perform(patch("/api/rides/{rideId}/offers/{driverId}/accept",
                        ride.getId(), addressedDriver.getId())
                        .with(authenticatedAs(otherDriver.getUser().getId(), "DRIVER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/rides/{rideId}/offers/{driverId}/accept",
                        ride.getId(), addressedDriver.getId())
                        .with(authenticatedAs(addressedDriver.getUser().getId(), "DRIVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    // Helpers

    private User createUser(String prefix, Role role) {
        long n = COUNTER.incrementAndGet();

        User user = new User();
        user.setName(prefix + " " + n);
        user.setEmail(prefix + "_" + n + "@test.com");
        user.setPhone("9" + String.format("%09d", n));
        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Vehicle createVehicle() {
        Vehicle vehicle = new Vehicle();
        vehicle.setRegistrationNumber("MH12SEC" + COUNTER.incrementAndGet());
        vehicle.setModel("Honda City");
        vehicle.setVehicleType(VehicleType.SEDAN);

        return vehicleRepository.saveAndFlush(vehicle);
    }

    private Driver createDriver(User driverUser) {
        Driver driver = new Driver();
        driver.setUser(driverUser);
        driver.setVehicle(createVehicle());
        driver.setLicenseNumber("LIC-SEC-" + COUNTER.incrementAndGet());
        driver.setStatus(DriverStatus.AVAILABLE);

        return driverRepository.saveAndFlush(driver);
    }

    private Ride createRide(User rider, Driver driver, RideStatus status) {
        Ride ride = new Ride();
        ride.setRider(rider);
        ride.setDriver(driver);
        ride.setPickupLocation("Pune Station");
        ride.setDropoffLocation("Hinjewadi");
        ride.setStatus(status);

        return rideRepository.saveAndFlush(ride);
    }

    // Creates an authenticated JWT request for the specified user and role.
    private RequestPostProcessor authenticatedAs(Long userId, String role) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> jwt
                        .claim("userId", userId)
                        .claim("role", role))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}