package com.drivetrackpro.repository;

import com.drivetrackpro.entity.Attendance;
import com.drivetrackpro.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByUserAndDate(User user, LocalDate date);
    List<Attendance> findByUserOrderByDateDesc(User user);
    List<Attendance> findByDate(LocalDate date);
    List<Attendance> findByDateBetween(LocalDate from, LocalDate to);
    List<Attendance> findByUserAndDateBetween(User user, LocalDate from, LocalDate to);
}
