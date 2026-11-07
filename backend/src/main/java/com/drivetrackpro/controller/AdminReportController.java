package com.drivetrackpro.controller;

import com.drivetrackpro.dto.AttendanceDto;
import com.drivetrackpro.dto.OtpLogDto;
import com.drivetrackpro.dto.WorkPointsSummaryDto;
import com.drivetrackpro.entity.Role;
import com.drivetrackpro.service.AttendanceService;
import com.drivetrackpro.service.OtpService;
import com.drivetrackpro.service.PayrollService;
import com.drivetrackpro.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminReportController {

    private final AttendanceService attendanceService;
    private final PayrollService payrollService;
    private final OtpService otpService;
    private final UserService userService;

    @GetMapping("/attendance/today")
    public List<AttendanceDto> today() {
        return attendanceService.forDate(LocalDate.now()).stream().map(AttendanceDto::from).toList();
    }

    @GetMapping("/attendance/by-date")
    public List<AttendanceDto> byDate(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return attendanceService.forDate(date).stream().map(AttendanceDto::from).toList();
    }

    @GetMapping("/attendance/range")
    public List<AttendanceDto> byRange(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return attendanceService.forRange(from, to).stream().map(AttendanceDto::from).toList();
    }

    @GetMapping("/work-points")
    public List<WorkPointsSummaryDto> workPoints(@RequestParam(required = false) Integer month,
                                                  @RequestParam(required = false) Integer year) {
        YearMonth ym = (month != null && year != null) ? YearMonth.of(year, month) : YearMonth.now();
        return payrollService.monthlySummaryAllStaff(ym.getMonthValue(), ym.getYear());
    }

    @GetMapping("/otp-logs")
    public List<OtpLogDto> otpLogs() {
        return otpService.recentLogs().stream().map(OtpLogDto::from).toList();
    }

    @GetMapping("/dashboard-summary")
    public Object dashboardSummary() {
        var today = attendanceService.forDate(LocalDate.now());
        long presentToday = today.stream().filter(a -> a.getCheckInTime() != null).count();
        long staffCount = userService.findByRole(Role.STAFF).size();
        long studentCount = userService.findByRole(Role.STUDENT).size();
        long activeDrivers = today.stream()
                .filter(a -> a.getUser().getStaffType() != null
                        && a.getUser().getStaffType().name().equals("DRIVER")
                        && a.getCheckInTime() != null && a.getCheckOutTime() == null)
                .count();
        return new java.util.HashMap<String, Object>() {{
            put("presentToday", presentToday);
            put("totalStaff", staffCount);
            put("totalStudents", studentCount);
            put("activeDriversOnRoute", activeDrivers);
        }};
    }
}
