package com.drivetrackpro.dto;

import com.drivetrackpro.entity.Payroll;
import com.drivetrackpro.entity.PayrollStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PayrollDto {
    private Long id;
    private Long userId;
    private String userName;
    private int month;
    private int year;
    private int totalPoints;
    private BigDecimal pointRate;
    private BigDecimal grossSalary;
    private PayrollStatus status;

    public static PayrollDto from(Payroll p) {
        return PayrollDto.builder()
                .id(p.getId())
                .userId(p.getUser().getId())
                .userName(p.getUser().getFullName())
                .month(p.getMonth())
                .year(p.getYear())
                .totalPoints(p.getTotalPoints())
                .pointRate(p.getPointRate())
                .grossSalary(p.getGrossSalary())
                .status(p.getStatus())
                .build();
    }
}
