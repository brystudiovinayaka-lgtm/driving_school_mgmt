package com.drivetrackpro.dto;

import com.drivetrackpro.entity.Attendance;
import com.drivetrackpro.entity.AttendanceStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class AttendanceDto {
    private Long id;
    private Long userId;
    private String userName;
    private LocalDate date;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private boolean geofenceValidatedCheckIn;
    private boolean geofenceValidatedCheckOut;
    private AttendanceStatus status;
    private long lateMinutes;
    private long earlyCheckoutMinutes;
    private int points;

    public static AttendanceDto from(Attendance a) {
        return AttendanceDto.builder()
                .id(a.getId())
                .userId(a.getUser().getId())
                .userName(a.getUser().getFullName())
                .date(a.getDate())
                .checkInTime(a.getCheckInTime())
                .checkOutTime(a.getCheckOutTime())
                .geofenceValidatedCheckIn(a.isGeofenceValidatedCheckIn())
                .geofenceValidatedCheckOut(a.isGeofenceValidatedCheckOut())
                .status(a.getStatus())
                .lateMinutes(a.getLateMinutes())
                .earlyCheckoutMinutes(a.getEarlyCheckoutMinutes())
                .points(a.getPoints())
                .build();
    }
}
