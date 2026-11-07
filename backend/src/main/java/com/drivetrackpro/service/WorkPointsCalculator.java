package com.drivetrackpro.service;

import com.drivetrackpro.entity.Attendance;
import com.drivetrackpro.entity.AttendanceStatus;
import com.drivetrackpro.entity.StaffType;
import com.drivetrackpro.entity.User;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Implements the "Work Points Calculation" rules from spec section 6.
 *
 * Point Allocation (per day):
 *   On-time check-in & check-out (full shift)        -> 10
 *   Late check-in (within 15 mins)                    -> 8
 *   Late check-in (15-30 mins)                         -> 5
 *   Late check-in (30+ mins)                           -> 2
 *   Early check-out (within 15 mins)                   -> 8
 *   Early check-out (15-30 mins)                       -> 5
 *   Absent (no OTP entered)                            -> 0
 *   Missed check-out (no GPS/manual entry)             -> 5 (half)
 *   Full GPS-tracked driving session                   -> +2 bonus
 *
 * When BOTH a late check-in and an early check-out occur on the same day, the worse
 * (lower) of the two component scores is used as the base, since the spec lists them
 * as alternative scenarios rather than additive deductions.
 */
@Component
public class WorkPointsCalculator {

    public void applyCheckIn(Attendance attendance, User user, LocalDateTime checkInTime) {
        long lateMinutes = Math.max(0, Duration.between(
                checkInTime.toLocalDate().atTime(user.getShiftStart()), checkInTime).toMinutes());
        attendance.setLateMinutes(lateMinutes);
        attendance.setStatus(lateMinutes > 0 ? AttendanceStatus.PRESENT_LATE : AttendanceStatus.IN_PROGRESS);
    }

    public void applyCheckOut(Attendance attendance, User user, LocalDateTime checkOutTime) {
        long earlyMinutes = Math.max(0, Duration.between(
                checkOutTime, checkOutTime.toLocalDate().atTime(user.getShiftEnd())).toMinutes());
        attendance.setEarlyCheckoutMinutes(earlyMinutes);

        int points = computeDayPoints(attendance.getLateMinutes(), earlyMinutes, false);

        boolean fullGpsDrivingSession = user.getStaffType() == StaffType.DRIVER
                && attendance.isGeofenceValidatedCheckIn()
                && attendance.isGeofenceValidatedCheckOut();
        if (fullGpsDrivingSession) {
            points += 2; // bonus per spec 6.3
        }

        attendance.setPoints(points);
        attendance.setStatus(earlyMinutes > 0
                ? AttendanceStatus.PRESENT_EARLY_CHECKOUT
                : (attendance.getLateMinutes() > 0 ? AttendanceStatus.PRESENT_LATE : AttendanceStatus.PRESENT_ON_TIME));
    }

    /** Called by the end-of-day job for staff who checked in but never checked out. */
    public int missedCheckoutPoints() {
        return 5;
    }

    public int absentPoints() {
        return 0;
    }

    private int computeDayPoints(long lateMinutes, long earlyMinutes, boolean missedCheckout) {
        if (missedCheckout) return missedCheckoutPoints();

        int latePoints = latePointsFor(lateMinutes);
        int earlyPoints = earlyPointsFor(earlyMinutes);

        if (lateMinutes == 0 && earlyMinutes == 0) return 10;
        return Math.min(latePoints, earlyPoints);
    }

    private int latePointsFor(long lateMinutes) {
        if (lateMinutes <= 0) return 10;
        if (lateMinutes <= 15) return 8;
        if (lateMinutes <= 30) return 5;
        return 2;
    }

    private int earlyPointsFor(long earlyMinutes) {
        if (earlyMinutes <= 0) return 10;
        if (earlyMinutes <= 15) return 8;
        if (earlyMinutes <= 30) return 5;
        return 2;
    }
}
