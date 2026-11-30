
package com.example.demo.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.demo.entity.UserLocation;

@Repository
public interface UserLocationRepository extends JpaRepository<UserLocation, Long> {

    Optional<UserLocation> findByUserId(Long userId);

    // Check whether user has a location record
    boolean existsByUser_Id(Long userId);

    // Delete location record before deleting user
    void deleteByUser_Id(Long userId);
}
