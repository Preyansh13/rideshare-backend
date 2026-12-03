package com.preyansh.ridesharing.integration;

import com.preyansh.ridesharing.dto.RideRequest;
import com.preyansh.ridesharing.dto.RideResponse;
import com.preyansh.ridesharing.exception.InvalidRideStatusException;
import com.preyansh.ridesharing.model.*;
import com.preyansh.ridesharing.repository.*;
import com.preyansh.ridesharing.service.RideOfferService;
import com.preyansh.ridesharing.service.RideService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
class RideWorkflowIntegrationTest {

    // Starts a real PostgreSQL container for this test class.
    @Container
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("rideshare_test")
                    .withUsername("test")
                    .withPassword("test");

    // Supplies PostgreSQL container connection details to Spring Boot.
    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private RideService rideService;

    @Autowired
    private RideOfferService rideOfferService;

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
    void shouldAcceptRideOfferAndExpireOtherPendingOffers() {

        // ARRANGE
        // 1. Create and persist a rider.
        User rider = new User();
        rider.setName("Integration Rider");
        rider.setEmail("rider_workflow@test.com");
        rider.setPhone("9000000001");
        rider.setRole(Role.RIDER);

        rider = userRepository.saveAndFlush(rider);

        // 2. Create two driver users.
        User driverUser1 = new User();
        driverUser1.setName("Integration Driver 1");
        driverUser1.setEmail("driver1_workflow@test.com");
        driverUser1.setPhone("9000000002");
        driverUser1.setRole(Role.DRIVER);

        driverUser1 = userRepository.saveAndFlush(driverUser1);

        User driverUser2 = new User();
        driverUser2.setName("Integration Driver 2");
        driverUser2.setEmail("driver2_workflow@test.com");
        driverUser2.setPhone("9000000003");
        driverUser2.setRole(Role.DRIVER);

        driverUser2 = userRepository.saveAndFlush(driverUser2);

        // 3. Create and persist two vehicles.
        Vehicle vehicle1 = new Vehicle();
        vehicle1.setRegistrationNumber("MH12AB1234");
        vehicle1.setModel("Honda City");
        vehicle1.setVehicleType(VehicleType.SEDAN);

        vehicle1 = vehicleRepository.saveAndFlush(vehicle1);

        Vehicle vehicle2 = new Vehicle();
        vehicle2.setRegistrationNumber("MH12AB5678");
        vehicle2.setModel("Hyundai Creta");
        vehicle2.setVehicleType(VehicleType.SUV);

        vehicle2 = vehicleRepository.saveAndFlush(vehicle2);

        // 4. Create two available drivers.
        Driver driver1 = new Driver();
        driver1.setUser(driverUser1);
        driver1.setVehicle(vehicle1);
        driver1.setLicenseNumber("LIC-WORKFLOW-001");
        driver1.setStatus(DriverStatus.AVAILABLE);

        driver1 = driverRepository.saveAndFlush(driver1);

        Driver driver2 = new Driver();
        driver2.setUser(driverUser2);
        driver2.setVehicle(vehicle2);
        driver2.setLicenseNumber("LIC-WORKFLOW-002");
        driver2.setStatus(DriverStatus.AVAILABLE);

        driver2 = driverRepository.saveAndFlush(driver2);

        // 5. Request a ride through the actual RideService.
        // The rider ID is now obtained from the authenticated JWT.
        authenticateAs(rider.getId());

        RideRequest request = new RideRequest(
                "Pune Station",
                "Hinjewadi"
        );

        RideResponse rideResponse = rideService.createRide(request);
        Long rideId = rideResponse.id();

        // 6. Create offers for both drivers.
        rideOfferService.createOffer(rideId, driver1.getId());
        rideOfferService.createOffer(rideId, driver2.getId());

        // ACT

        // Driver 1 accepts the ride offer.
        rideOfferService.acceptOffer(rideId, driver1.getId());

        // ASSERT

        // 7. Verify that the ride was assigned to Driver 1.
        Ride savedRide = rideRepository.findById(rideId).orElseThrow();

        assertThat(savedRide.getStatus())
                .isEqualTo(RideStatus.ACCEPTED);

        assertThat(savedRide.getDriver().getId())
                .isEqualTo(driver1.getId());

        // 8. Verify that Driver 1 is now busy.
        Driver savedDriver1 = driverRepository.findById(driver1.getId())
                .orElseThrow();

        assertThat(savedDriver1.getStatus())
                .isEqualTo(DriverStatus.BUSY);

        // 9. Verify that Driver 2 remains available.
        Driver savedDriver2 = driverRepository.findById(driver2.getId())
                .orElseThrow();

        assertThat(savedDriver2.getStatus())
                .isEqualTo(DriverStatus.AVAILABLE);

        // 10. Verify that Driver 1's offer was accepted.
        RideOffer acceptedOffer = rideOfferRepository
                .findByRide_IdAndDriver_Id(rideId, driver1.getId())
                .orElseThrow();

        assertThat(acceptedOffer.getStatus())
                .isEqualTo(RideOfferStatus.ACCEPTED);

        // 11. Verify that Driver 2's pending offer expired.
        RideOffer expiredOffer = rideOfferRepository
                .findByRide_IdAndDriver_Id(rideId, driver2.getId())
                .orElseThrow();

        assertThat(expiredOffer.getStatus())
                .isEqualTo(RideOfferStatus.EXPIRED);
    }

    @Test
    void shouldCompleteRideLifecycleAndMakeDriverAvailableAgain() {

        // ARRANGE: Create a rider.
        User rider = new User();
        rider.setName("Lifecycle Rider");
        rider.setEmail("rider_lifecycle@test.com");
        rider.setPhone("9000000011");
        rider.setRole(Role.RIDER);
        rider = userRepository.saveAndFlush(rider);

        // ARRANGE: Create a driver user.
        User driverUser = new User();
        driverUser.setName("Lifecycle Driver");
        driverUser.setEmail("driver_lifecycle@test.com");
        driverUser.setPhone("9000000012");
        driverUser.setRole(Role.DRIVER);
        driverUser = userRepository.saveAndFlush(driverUser);

        // ARRANGE: Register the driver's vehicle.
        Vehicle vehicle = new Vehicle();
        vehicle.setRegistrationNumber("MH12LC1234");
        vehicle.setModel("Maruti Swift");
        vehicle.setVehicleType(VehicleType.HATCHBACK);
        vehicle = vehicleRepository.saveAndFlush(vehicle);

        // ARRANGE: Create an available driver.
        Driver driver = new Driver();
        driver.setUser(driverUser);
        driver.setVehicle(vehicle);
        driver.setLicenseNumber("LIC-LIFECYCLE-001");
        driver.setStatus(DriverStatus.AVAILABLE);
        driver = driverRepository.saveAndFlush(driver);

        // ACT: Create a ride.
        authenticateAs(rider.getId());

        RideRequest request = new RideRequest(
                "Pune Station",
                "Hinjewadi"
        );

        RideResponse rideResponse = rideService.createRide(request);
        Long rideId = rideResponse.id();

        // ACT: Create and accept the driver's offer.
        rideOfferService.createOffer(rideId, driver.getId());
        rideOfferService.acceptOffer(rideId, driver.getId());

        // Verify the ride has been accepted.
        Ride acceptedRide = rideRepository.findById(rideId).orElseThrow();
        assertThat(acceptedRide.getStatus()).isEqualTo(RideStatus.ACCEPTED);

        // Verify the driver becomes busy after accepting.
        Driver busyDriver = driverRepository.findById(driver.getId()).orElseThrow();
        assertThat(busyDriver.getStatus()).isEqualTo(DriverStatus.BUSY);

        // ACT: Start the ride.
        rideService.startRide(rideId);

        Ride startedRide = rideRepository.findById(rideId).orElseThrow();
        assertThat(startedRide.getStatus()).isEqualTo(RideStatus.IN_PROGRESS);

        // ACT: Complete the ride.
        rideService.completeRide(rideId);

        // ASSERT: Verify the ride is completed.
        Ride completedRide = rideRepository.findById(rideId).orElseThrow();
        assertThat(completedRide.getStatus()).isEqualTo(RideStatus.COMPLETED);

        // ASSERT: Verify the driver becomes available again.
        Driver availableDriver = driverRepository.findById(driver.getId()).orElseThrow();
        assertThat(availableDriver.getStatus()).isEqualTo(DriverStatus.AVAILABLE);
    }

    @Test
    void shouldAllowOnlyOneDriverToAcceptRideConcurrently() throws Exception {

        // ARRANGE: Create a rider.
        User rider = new User();
        rider.setName("Concurrent Rider");
        rider.setEmail("rider_concurrent@test.com");
        rider.setPhone("9000000021");
        rider.setRole(Role.RIDER);
        rider = userRepository.saveAndFlush(rider);

        // ARRANGE: Create two driver users.
        User driverUser1 = new User();
        driverUser1.setName("Concurrent Driver 1");
        driverUser1.setEmail("driver1_concurrent@test.com");
        driverUser1.setPhone("9000000022");
        driverUser1.setRole(Role.DRIVER);
        driverUser1 = userRepository.saveAndFlush(driverUser1);

        User driverUser2 = new User();
        driverUser2.setName("Concurrent Driver 2");
        driverUser2.setEmail("driver2_concurrent@test.com");
        driverUser2.setPhone("9000000023");
        driverUser2.setRole(Role.DRIVER);
        driverUser2 = userRepository.saveAndFlush(driverUser2);

        // ARRANGE: Register two vehicles.
        Vehicle vehicle1 = new Vehicle();
        vehicle1.setRegistrationNumber("MH12CC1234");
        vehicle1.setModel("Honda City");
        vehicle1.setVehicleType(VehicleType.SEDAN);
        vehicle1 = vehicleRepository.saveAndFlush(vehicle1);

        Vehicle vehicle2 = new Vehicle();
        vehicle2.setRegistrationNumber("MH12CC5678");
        vehicle2.setModel("Hyundai Creta");
        vehicle2.setVehicleType(VehicleType.SUV);
        vehicle2 = vehicleRepository.saveAndFlush(vehicle2);

        // ARRANGE: Create two available drivers.
        Driver driver1 = new Driver();
        driver1.setUser(driverUser1);
        driver1.setVehicle(vehicle1);
        driver1.setLicenseNumber("LIC-CONCURRENT-001");
        driver1.setStatus(DriverStatus.AVAILABLE);
        driver1 = driverRepository.saveAndFlush(driver1);

        Driver driver2 = new Driver();
        driver2.setUser(driverUser2);
        driver2.setVehicle(vehicle2);
        driver2.setLicenseNumber("LIC-CONCURRENT-002");
        driver2.setStatus(DriverStatus.AVAILABLE);
        driver2 = driverRepository.saveAndFlush(driver2);

        // ARRANGE: Create one ride and two pending offers.
        authenticateAs(rider.getId());

        RideRequest request = new RideRequest(
                "Pune Station",
                "Hinjewadi"
        );

        Long rideId = rideService.createRide(request).id();

        rideOfferService.createOffer(rideId, driver1.getId());
        rideOfferService.createOffer(rideId, driver2.getId());

        // Both threads wait until they are ready to attempt acceptance.
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        // Store driver IDs in effectively final variables for lambda usage.
        final Long driver1Id = driver1.getId();
        final Long driver2Id = driver2.getId();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // Submit both acceptance attempts to separate threads.
            Future<Boolean> firstResult = executor.submit(() ->
                    attemptConcurrentAcceptance(rideId, driver1Id, ready, start));

            Future<Boolean> secondResult = executor.submit(() ->
                    attemptConcurrentAcceptance(rideId, driver2Id, ready, start));

            // Wait until both threads are ready.
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();

            // Release both threads at approximately the same time.
            start.countDown();

            boolean firstAccepted = firstResult.get(30, TimeUnit.SECONDS);
            boolean secondAccepted = secondResult.get(30, TimeUnit.SECONDS);

            // Exactly one driver must successfully accept the ride.
            assertThat(firstAccepted).isNotEqualTo(secondAccepted);

            // ASSERT: Verify the ride has only one assigned driver.
            Ride savedRide = rideRepository.findById(rideId).orElseThrow();
            assertThat(savedRide.getStatus()).isEqualTo(RideStatus.ACCEPTED);

            Long winningDriverId = savedRide.getDriver().getId();

            // ASSERT: Verify the winning driver's offer is accepted.
            RideOffer winningOffer = rideOfferRepository
                    .findByRide_IdAndDriver_Id(rideId, winningDriverId)
                    .orElseThrow();

            assertThat(winningOffer.getStatus()).isEqualTo(RideOfferStatus.ACCEPTED);

            // ASSERT: Verify the losing offer is expired.
            Long losingDriverId = winningDriverId.equals(driver1.getId())
                    ? driver2.getId()
                    : driver1.getId();

            RideOffer losingOffer = rideOfferRepository
                    .findByRide_IdAndDriver_Id(rideId, losingDriverId)
                    .orElseThrow();

            assertThat(losingOffer.getStatus()).isEqualTo(RideOfferStatus.EXPIRED);

            // ASSERT: Only the winning driver should be BUSY.
            Driver winningDriver = driverRepository.findById(winningDriverId).orElseThrow();
            Driver losingDriver = driverRepository.findById(losingDriverId).orElseThrow();

            assertThat(winningDriver.getStatus()).isEqualTo(DriverStatus.BUSY);
            assertThat(losingDriver.getStatus()).isEqualTo(DriverStatus.AVAILABLE);

        } finally {
            // Always release waiting threads and shut down the executor.
            start.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void shouldPreventDuplicateRideOffersAtDatabaseLevel() {

        // ARRANGE: Create a ride and an available driver.
        RideAndDriver testData = createRideAndDriver(
                "duplicate_db",
                "41",
                "MH12DD1234"
        );

        Ride ride = rideRepository.findById(testData.rideId()).orElseThrow();
        Driver driver = driverRepository.findById(testData.driverId()).orElseThrow();

        // ACT: Create and persist the first offer.
        RideOffer firstOffer = new RideOffer();
        firstOffer.setRide(ride);
        firstOffer.setDriver(driver);
        firstOffer.setStatus(RideOfferStatus.PENDING);

        rideOfferRepository.saveAndFlush(firstOffer);

        // ASSERT: PostgreSQL must reject another offer for the same ride-driver pair.
        RideOffer duplicateOffer = new RideOffer();
        duplicateOffer.setRide(ride);
        duplicateOffer.setDriver(driver);
        duplicateOffer.setStatus(RideOfferStatus.PENDING);

        assertThatThrownBy(() ->
                rideOfferRepository.saveAndFlush(duplicateOffer)
        ).isInstanceOf(DataIntegrityViolationException.class);

        // Verify that only one pending offer exists in the database.
        assertThat(
                rideOfferRepository.findByRide_IdAndStatus(
                        testData.rideId(),
                        RideOfferStatus.PENDING
                )
        ).hasSize(1);
    }

    @Test
    void shouldPreventConcurrentDuplicateRideOfferCreation() throws Exception {

        // ARRANGE: Create a ride and an available driver.
        RideAndDriver testData = createRideAndDriver(
                "duplicate_concurrent",
                "42",
                "MH12DC1234"
        );

        // Both threads wait until they are ready to create the same offer.
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        // Store IDs in effectively final variables for lambda usage.
        final Long rideId = testData.rideId();
        final Long driverId = testData.driverId();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // Submit both offer creation attempts to separate threads.
            Future<Boolean> firstResult = executor.submit(() ->
                    attemptConcurrentOfferCreation(rideId, driverId, ready, start));

            Future<Boolean> secondResult = executor.submit(() ->
                    attemptConcurrentOfferCreation(rideId, driverId, ready, start));

            // Wait until both threads are ready.
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();

            // Release both threads at approximately the same time.
            start.countDown();

            boolean firstCreated = firstResult.get(30, TimeUnit.SECONDS);
            boolean secondCreated = secondResult.get(30, TimeUnit.SECONDS);

            // Exactly one request must successfully create the offer.
            assertThat(firstCreated).isNotEqualTo(secondCreated);

            // ASSERT: Verify that only one offer exists for the ride-driver pair.
            assertThat(
                    rideOfferRepository.findByRide_IdAndStatus(
                            rideId,
                            RideOfferStatus.PENDING
                    )
            ).hasSize(1);

            RideOffer savedOffer = rideOfferRepository
                    .findByRide_IdAndDriver_Id(rideId, driverId)
                    .orElseThrow();

            assertThat(savedOffer.getStatus()).isEqualTo(RideOfferStatus.PENDING);

        } finally {
            // Always release waiting threads and shut down the executor.
            start.countDown();
            executor.shutdownNow();
        }
    }

    private RideAndDriver createRideAndDriver(
            String emailSuffix,
            String phoneSuffix,
            String registrationNumber
    ) {

        // ARRANGE: Create and persist a rider.
        User rider = new User();
        rider.setName("Duplicate Offer Rider");
        rider.setEmail("rider_" + emailSuffix + "@test.com");
        rider.setPhone("90000000" + phoneSuffix);
        rider.setRole(Role.RIDER);

        rider = userRepository.saveAndFlush(rider);

        // ARRANGE: Create and persist a driver user.
        User driverUser = new User();
        driverUser.setName("Duplicate Offer Driver");
        driverUser.setEmail("driver_" + emailSuffix + "@test.com");
        driverUser.setPhone("91000000" + phoneSuffix);
        driverUser.setRole(Role.DRIVER);

        driverUser = userRepository.saveAndFlush(driverUser);

        // ARRANGE: Create and persist a vehicle.
        Vehicle vehicle = new Vehicle();
        vehicle.setRegistrationNumber(registrationNumber);
        vehicle.setModel("Honda City");
        vehicle.setVehicleType(VehicleType.SEDAN);

        vehicle = vehicleRepository.saveAndFlush(vehicle);

        // ARRANGE: Create and persist an available driver.
        Driver driver = new Driver();
        driver.setUser(driverUser);
        driver.setVehicle(vehicle);
        driver.setLicenseNumber("LIC-" + emailSuffix.toUpperCase());
        driver.setStatus(DriverStatus.AVAILABLE);

        driver = driverRepository.saveAndFlush(driver);

        // ARRANGE: Create a ride through the actual RideService.
        // The rider ID is now obtained from the authenticated JWT.
        authenticateAs(rider.getId());

        RideRequest request = new RideRequest(
                "Pune Station",
                "Hinjewadi"
        );

        RideResponse rideResponse = rideService.createRide(request);

        return new RideAndDriver(rideResponse.id(), driver.getId());
    }

    private boolean attemptConcurrentOfferCreation(
            Long rideId,
            Long driverId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        // Signal that this thread is ready.
        ready.countDown();

        // Wait until both threads are released together.
        start.await();

        try {
            rideOfferService.createOffer(rideId, driverId);
            return true;
        } catch (InvalidRideStatusException exception) {
            // Another request has already created an offer for this ride-driver pair.
            return false;
        }
    }

    private record RideAndDriver(Long rideId, Long driverId) {
    }

    private boolean attemptConcurrentAcceptance(
            Long rideId,
            Long driverId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        // Signal that this thread is ready.
        ready.countDown();

        // Wait until both threads are released together.
        start.await();

        try {
            rideOfferService.acceptOffer(rideId, driverId);
            return true;
        } catch (InvalidRideStatusException exception) {
            // Another driver has already accepted the ride.
            return false;
        }
    }

    // Sets up authentication using a JWT containing the specified user ID.
    private void authenticateAs(Long userId) {

        // Create a test JWT with the userId and role claims.
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("userId", userId)
                .claim("role", "RIDER")
                .build();

        // Set the JWT as the current authenticated user.
        SecurityContextHolder.getContext()
                .setAuthentication(new JwtAuthenticationToken(jwt));
    }

    // Clear the security context after each test.
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}