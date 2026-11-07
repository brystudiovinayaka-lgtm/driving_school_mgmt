package com.drivetrackpro.repository;

import com.drivetrackpro.entity.Geofence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeofenceRepository extends JpaRepository<Geofence, Long> {
    List<Geofence> findByActiveTrue();
}
