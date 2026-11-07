package com.drivetrackpro.entity;

/**
 * Only meaningful when Role == STAFF.
 * DRIVER / INSTRUCTOR -> require GPS + geofence validated check-in/out.
 * OFFICE_STAFF -> OTP + manual time entry only (no GPS requirement).
 */
public enum StaffType {
    DRIVER,
    INSTRUCTOR,
    OFFICE_STAFF
}
