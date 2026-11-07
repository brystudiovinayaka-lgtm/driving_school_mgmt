package com.drivetrackpro.dto;

import com.drivetrackpro.entity.OtpToken;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class OtpLogDto {
    private Long id;
    private String userName;
    private String phone;
    private LocalDateTime generatedAt;
    private LocalDateTime expiresAt;
    private boolean used;
    private String deliveryChannel;
    private String deliveryStatus;

    public static OtpLogDto from(OtpToken t) {
        return OtpLogDto.builder()
                .id(t.getId())
                .userName(t.getUser().getFullName())
                .phone(t.getUser().getPhone())
                .generatedAt(t.getGeneratedAt())
                .expiresAt(t.getExpiresAt())
                .used(t.isUsed())
                .deliveryChannel(t.getDeliveryChannel())
                .deliveryStatus(t.getDeliveryStatus())
                .build();
    }
}
