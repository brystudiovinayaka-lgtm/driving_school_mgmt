package com.drivetrackpro.dto;

import lombok.Data;

@Data
public class CheckInOutRequest {
    // Optional - only required for DRIVER / INSTRUCTOR staff types
    private Double latitude;
    private Double longitude;
}
