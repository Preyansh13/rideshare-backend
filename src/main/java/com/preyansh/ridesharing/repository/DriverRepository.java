package com.preyansh.ridesharing.repository;

import com.preyansh.ridesharing.model.Driver;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// Repository interface for performing database operations on Driver entities.
public interface DriverRepository extends JpaRepository<Driver, Long> {
    // Retrieves a driver while acquiring a pessimistic write lock.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Driver d WHERE d.id = :id")
    Optional<Driver> findByIdForUpdate(@Param("id") Long id);
    // Checks whether a vehicle is already assigned to a driver.
    // Used to prevent deletion of an assigned vehicle.
    boolean existsByVehicle_Id(Long vehicleId);
    // Authorization: checks whether the driver profile belongs to the given user.
    boolean existsByIdAndUser_Id(Long id, Long userId);
    // Authorization: checks whether the vehicle is assigned to the given user's driver profile.
    boolean existsByVehicle_IdAndUser_Id(Long vehicleId, Long userId);
}