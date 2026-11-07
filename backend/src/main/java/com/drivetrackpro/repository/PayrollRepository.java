package com.drivetrackpro.repository;

import com.drivetrackpro.entity.Payroll;
import com.drivetrackpro.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {
    List<Payroll> findByMonthAndYear(int month, int year);
    Optional<Payroll> findByUserAndMonthAndYear(User user, int month, int year);
    List<Payroll> findByUserOrderByYearDescMonthDesc(User user);
}
