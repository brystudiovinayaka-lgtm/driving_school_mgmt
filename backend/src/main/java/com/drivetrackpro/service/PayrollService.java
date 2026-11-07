package com.drivetrackpro.service;

import com.drivetrackpro.dto.WorkPointsSummaryDto;
import com.drivetrackpro.entity.*;
import com.drivetrackpro.exception.ApiException;
import com.drivetrackpro.repository.AttendanceRepository;
import com.drivetrackpro.repository.PayrollRepository;
import com.drivetrackpro.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PayrollService {

    private final UserRepository userRepository;
    private final AttendanceRepository attendanceRepository;
    private final PayrollRepository payrollRepository;

    public WorkPointsSummaryDto monthlySummaryFor(User user, int month, int year) {
        YearMonth ym = YearMonth.of(year, month);
        List<Attendance> records = attendanceRepository.findByUserAndDateBetween(
                user, ym.atDay(1), ym.atEndOfMonth());

        int totalPoints = records.stream().mapToInt(Attendance::getPoints).sum();
        long present = records.stream().filter(a -> a.getStatus() != AttendanceStatus.ABSENT).count();
        long absent = records.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();

        return new WorkPointsSummaryDto(user.getId(), user.getFullName(), month, year,
                totalPoints, (int) present, (int) absent);
    }

    public List<WorkPointsSummaryDto> monthlySummaryAllStaff(int month, int year) {
        List<WorkPointsSummaryDto> result = new ArrayList<>();
        for (User u : userRepository.findByRole(Role.STAFF)) {
            result.add(monthlySummaryFor(u, month, year));
        }
        return result;
    }

    /** Generates (or regenerates, while DRAFT) payroll for every active staff member for a month, and locks their points. */
    public List<Payroll> generatePayroll(int month, int year) {
        List<Payroll> results = new ArrayList<>();
        YearMonth ym = YearMonth.of(year, month);

        for (User u : userRepository.findByRole(Role.STAFF)) {
            if (!u.isActive()) continue;

            Payroll existing = payrollRepository.findByUserAndMonthAndYear(u, month, year).orElse(null);
            if (existing != null && existing.getStatus() != PayrollStatus.DRAFT) {
                results.add(existing); // already approved/paid - don't overwrite
                continue;
            }

            List<Attendance> records = attendanceRepository.findByUserAndDateBetween(u, ym.atDay(1), ym.atEndOfMonth());
            int totalPoints = records.stream().mapToInt(Attendance::getPoints).sum();

            records.forEach(a -> a.setPointsLocked(true));
            attendanceRepository.saveAll(records);

//            BigDecimal gross = u.getPointRate().multiply(BigDecimal.valueOf(totalPoints));

            Payroll payroll = existing != null ? existing : Payroll.builder().user(u).month(month).year(year).build();
            payroll.setTotalPoints(totalPoints);
//            payroll.setPointRate(u.getPointRate());
//            payroll.setGrossSalary(gross);
            payroll.setStatus(PayrollStatus.DRAFT);

            results.add(payrollRepository.save(payroll));
        }
        return results;
    }

    public List<Payroll> forMonth(int month, int year) {
        return payrollRepository.findByMonthAndYear(month, year);
    }

    public Payroll approve(Long payrollId) {
        Payroll p = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll record not found"));
        p.setStatus(PayrollStatus.APPROVED);
        return payrollRepository.save(p);
    }

    public Payroll markPaid(Long payrollId) {
        Payroll p = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payroll record not found"));
        if (p.getStatus() != PayrollStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payroll must be approved before it can be marked as paid");
        }
        p.setStatus(PayrollStatus.PAID);
        return payrollRepository.save(p);
    }

    public List<Payroll> historyFor(User user) {
        return payrollRepository.findByUserOrderByYearDescMonthDesc(user);
    }
}
