package com.drivetrackpro.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance", uniqueConstraints = {
        @UniqueConstraint(name = "uq_user_date", columnNames = {"user_id", "attendance_date"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate date;

    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;

    private Double checkInLat;
    private Double checkInLng;
    private Double checkOutLat;
    private Double checkOutLng;

    @Builder.Default
    private boolean geofenceValidatedCheckIn = false;
    @Builder.Default
    private boolean geofenceValidatedCheckOut = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AttendanceStatus status;

    private long lateMinutes;
    private long earlyCheckoutMinutes;

    @Column(nullable = false)
    @Builder.Default
    private int points = 0;

    @Builder.Default
    private boolean pointsLocked = false; // locked once monthly payroll is generated
}
