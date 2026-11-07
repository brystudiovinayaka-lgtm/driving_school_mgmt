package com.drivetrackpro.entity;

import java.time.LocalDateTime;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "app_users", indexes = {
        @Index(name = "idx_user_phone", columnList = "phone", unique = true),
//        @Index(name = "idx_user_email", columnList = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true, length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // Only relevant when role == STAFF
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private StaffType staffType;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    // Scheduled shift/class window used for lateness & work-point calculations
    @Builder.Default
    private LocalTime shiftStart = LocalTime.of(9, 0);

    @Builder.Default
    private LocalTime shiftEnd = LocalTime.of(17, 0);

    // Home geofence (school premises) this user is expected to check in at. Nullable = any active geofence allowed.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "geofence_id")
    private Geofence assignedGeofence;

    @JsonIgnore
    @Column(nullable = false)
    @Builder.Default
    private int failedOtpAttempts = 0;

    @JsonIgnore
    private LocalDateTime lockedUntil;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public boolean isLocked() {
        return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
    }
    
    @Column(precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private Integer totalAmount = 0;

    @Column(precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private Integer amountPaid = 0;
    
    public Integer getBalanceAmount() {
    	Integer Balance = 0;
    	Integer total = totalAmount == null
                ? 0
                : totalAmount;

    	Integer paid = amountPaid == null
                ? 0
                : amountPaid;

        return  Balance = total-paid;
    }
}
