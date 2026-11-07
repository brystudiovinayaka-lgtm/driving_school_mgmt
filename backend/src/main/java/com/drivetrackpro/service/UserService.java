package com.drivetrackpro.service;

import java.time.LocalTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.drivetrackpro.dto.CreateUserRequest;
import com.drivetrackpro.entity.Geofence;
import com.drivetrackpro.entity.Role;
import com.drivetrackpro.entity.StaffType;
import com.drivetrackpro.entity.User;
import com.drivetrackpro.exception.ApiException;
import com.drivetrackpro.repository.GeofenceRepository;
import com.drivetrackpro.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final GeofenceRepository geofenceRepository;

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public List<User> findByRole(Role role) {
        return userRepository.findByRole(role);
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "User not found"
                ));
    }

    public User create(CreateUserRequest req) {

        if (userRepository.existsByPhone(req.getPhone())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "A user with this phone number already exists"
            );
        }

        Geofence geofence = null;

        if (req.getGeofenceId() != null) {
            geofence = geofenceRepository.findById(req.getGeofenceId())
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.NOT_FOUND,
                            "Geofence not found"
                    ));
        }

        /*
         * Students must have a location.
         */
        if (req.getRole() == Role.STUDENT && geofence == null) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "A location must be assigned to a student."
            );
        }

        /*
         * Drivers must have a location.
         */
        if (req.getRole() == Role.STAFF
                && req.getStaffType() == StaffType.DRIVER
                && geofence == null) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "A location must be assigned to a driver."
            );
        }

        /*
         * Student fee details.
         *
         * totalAmount = total course fee
         * amountPaid = amount already paid
         */
        Integer totalCourseAmount = 0;
        Integer amountPaid = 0;

        if (req.getRole() == Role.STUDENT) {

            if (req.getTotalCourseAmount() != null) {
                totalCourseAmount = req.getTotalCourseAmount();
            }

            if (req.getAmountPaid() != null) {
                amountPaid = req.getAmountPaid();
            }

            validateStudentAmounts(totalCourseAmount, amountPaid);
        }

        User user = User.builder()
                .fullName(req.getFullName())
                .phone(req.getPhone())
                .role(req.getRole())
                .staffType(
                        req.getRole() == Role.STAFF
                                ? req.getStaffType()
                                : null
                )
                .active(true)
                .shiftStart(
                        req.getShiftStart() != null
                                ? req.getShiftStart()
                                : LocalTime.of(9, 0)
                )
                .shiftEnd(
                        req.getShiftEnd() != null
                                ? req.getShiftEnd()
                                : LocalTime.of(17, 0)
                )
                .totalAmount(totalCourseAmount)
                .amountPaid(amountPaid)
                .assignedGeofence(geofence)
                .build();

        return userRepository.save(user);
    }

    public User update(Long id, CreateUserRequest req) {

        User user = findById(id);

        /*
         * Check whether the phone number is being changed.
         *
         * We should allow the current user's own phone number,
         * but prevent using another user's phone number.
         */
        if (req.getPhone() != null
                && !req.getPhone().equals(user.getPhone())
                && userRepository.existsByPhone(req.getPhone())) {

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "A user with this phone number already exists"
            );
        }

        /*
         * Find the requested geofence.
         */
        Geofence geofence = null;

        if (req.getGeofenceId() != null) {

            geofence = geofenceRepository.findById(req.getGeofenceId())
                    .orElseThrow(() -> new ApiException(
                            HttpStatus.NOT_FOUND,
                            "Geofence not found"
                    ));
        }

        /*
         * Students must always have a location.
         */
        if (req.getRole() == Role.STUDENT && geofence == null) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "A location must be assigned to a student."
            );
        }

        /*
         * Drivers must always have a location.
         */
        if (req.getRole() == Role.STAFF
                && req.getStaffType() == StaffType.DRIVER
                && geofence == null) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "A location must be assigned to a driver."
            );
        }

        /*
         * Basic user information.
         */
        if (req.getFullName() != null && !req.getFullName().isBlank()) {
            user.setFullName(req.getFullName());
        }

        if (req.getPhone() != null && !req.getPhone().isBlank()) {
            user.setPhone(req.getPhone());
        }

        /*
         * Role.
         */
        if (req.getRole() != null) {
            user.setRole(req.getRole());
        }

        /*
         * Staff type only applies to STAFF.
         */
        user.setStaffType(
                req.getRole() == Role.STAFF
                        ? req.getStaffType()
                        : null
        );

        /*
         * Shift.
         */
        if (req.getShiftStart() != null) {
            user.setShiftStart(req.getShiftStart());
        }

        if (req.getShiftEnd() != null) {
            user.setShiftEnd(req.getShiftEnd());
        }

        /*
         * Location.
         */
        user.setAssignedGeofence(geofence);

        /*
         * Student fee/payment update.
         *
         * This is important for the new Student "Update" button.
         */
        if (req.getRole() == Role.STUDENT) {

            Integer totalCourseAmount =
                    req.getTotalCourseAmount() != null
                            ? req.getTotalCourseAmount()
                            : user.getTotalAmount();

            Integer amountPaid =
                    req.getAmountPaid() != null
                            ? req.getAmountPaid()
                            : user.getAmountPaid();

            validateStudentAmounts(
                    totalCourseAmount,
                    amountPaid
            );

            user.setTotalAmount(totalCourseAmount);
            user.setAmountPaid(amountPaid);

        } else {

            /*
             * Fees do not apply to STAFF/ADMIN.
             */
            user.setTotalAmount(0);
            user.setAmountPaid(0);
        }

        return userRepository.save(user);
    }

    private void validateStudentAmounts(
            Integer totalCourseAmount,
            Integer amountPaid) {

        if (totalCourseAmount == null) {
            totalCourseAmount = 0;
        }

        if (amountPaid == null) {
            amountPaid = 0;
        }

        if (totalCourseAmount < 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Total course amount cannot be negative"
            );
        }

        if (amountPaid < 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Amount paid cannot be negative"
            );
        }

        if (amountPaid > totalCourseAmount) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Amount paid cannot be greater than total course amount"
            );
        }
    }

    public User setActive(Long id, boolean active) {

        User user = findById(id);

        user.setActive(active);

        return userRepository.save(user);
    }

    public User resetLock(Long id) {

        User user = findById(id);

        user.setFailedOtpAttempts(0);
        user.setLockedUntil(null);

        return userRepository.save(user);
    }
}