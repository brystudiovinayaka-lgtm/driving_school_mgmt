package com.drivetrackpro.dto;

import com.drivetrackpro.entity.Role;
import com.drivetrackpro.entity.StaffType;
import com.drivetrackpro.entity.User;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
@Builder
public class UserDto {
    private Long id;
    private String fullName;
    private String phone;
    private Role role;
    private StaffType staffType;
    private boolean active;
    private LocalTime shiftStart;
    private LocalTime shiftEnd;
    private Long assignedGeofenceId;
    private String assignedGeofenceName;
    private Integer totalAmount;
    private Integer amountPaid;
    private Integer balanceAmount;

    public static UserDto from(User u) {
        return UserDto.builder()
                .id(u.getId())
                .fullName(u.getFullName())
                .phone(u.getPhone())
                .role(u.getRole())
                .staffType(u.getStaffType())
                .active(u.isActive())
                .shiftStart(u.getShiftStart())
                .shiftEnd(u.getShiftEnd())
                .totalAmount(u.getTotalAmount())
                .amountPaid(u.getAmountPaid())
                .balanceAmount(u.getBalanceAmount())
                .assignedGeofenceId(u.getAssignedGeofence() != null ? u.getAssignedGeofence().getId() : null)
                .assignedGeofenceName(u.getAssignedGeofence() != null ? u.getAssignedGeofence().getName() : null)
                .build();
    }
}
