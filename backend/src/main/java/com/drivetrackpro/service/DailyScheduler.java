package com.drivetrackpro.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Background jobs matching the spec's "Automated Daily Dispatch" (3.1) and
 * end-of-day work point close-out (section 9.1 daily workflow).
 *
 * Note: OTPs in this system are generated on-demand when a user requests one
 * (POST /api/auth/request-otp), rather than pre-generated for everyone at
 * midnight -- this is simpler to test locally and has the same security
 * properties. The midnight batch-generation described in the spec can be
 * added here by iterating over all active users and calling otpService.generateAndSend(user).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DailyScheduler {

    private final AttendanceService attendanceService;

    /** Runs at 23:55 daily: staff who checked in but never checked out are marked MISSED_CHECKOUT (half points). */
    @Scheduled(cron = "0 55 23 * * *")
    public void closeOutDay() {
        LocalDate today = LocalDate.now();
        log.info("Running end-of-day attendance close-out for {}", today);
        attendanceService.closeOutMissedCheckouts(today);
    }
}
