package com.drivetrackpro.dto;

import com.drivetrackpro.entity.Role;
import com.drivetrackpro.entity.StaffType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
public class CreateUserRequest {
    @NotBlank
    private String fullName;

    @NotBlank
    private String phone;

    @NotNull
    private Role role;

    private StaffType staffType;

    private LocalTime shiftStart;
    private LocalTime shiftEnd;
    private Long geofenceId;
    
    private Integer totalCourseAmount;

    private Integer amountPaid;
}
