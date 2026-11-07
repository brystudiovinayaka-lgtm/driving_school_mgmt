package com.drivetrackpro.repository;

import com.drivetrackpro.entity.Role;
import com.drivetrackpro.entity.User;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByPhone(String phone);
    List<User> findByRole(Role role);
    List<User> findByRoleAndAssignedGeofence_Id(Role role, Long geofenceId);
    boolean existsByPhone(String phone);
}
