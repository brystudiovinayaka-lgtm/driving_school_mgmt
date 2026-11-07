package com.drivetrackpro.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class WorkPointsSummaryDto {
    private Long userId;
    private String userName;
    private int month;
    private int year;
    private int totalPoints;
    private int daysPresent;
    private int daysAbsent;
}
