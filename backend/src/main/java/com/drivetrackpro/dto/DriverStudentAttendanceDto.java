package com.drivetrackpro.dto;

import com.drivetrackpro.entity.AttendanceStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DriverStudentAttendanceDto {

    private Long studentId;
    
    private String studentName;

    private boolean presentToday;

    private LocalDateTime markedAt;

    private AttendanceStatus status;
}