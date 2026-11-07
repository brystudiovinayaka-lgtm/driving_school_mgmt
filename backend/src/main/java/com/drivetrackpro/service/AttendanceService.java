package com.drivetrackpro.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.drivetrackpro.dto.DriverStudentAttendanceDto;
import com.drivetrackpro.entity.Attendance;
import com.drivetrackpro.entity.AttendanceStatus;
import com.drivetrackpro.entity.Role;
import com.drivetrackpro.entity.StaffType;
import com.drivetrackpro.entity.User;
import com.drivetrackpro.exception.ApiException;
import com.drivetrackpro.repository.AttendanceRepository;
import com.drivetrackpro.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AttendanceService {

	private final AttendanceRepository attendanceRepository;
	private final UserRepository userRepository;
	private final GeofenceService geofenceService;
	private final WorkPointsCalculator workPointsCalculator;

	private Attendance getOrCreateToday(User user) {
		LocalDate today = LocalDate.now();
		return attendanceRepository.findByUserAndDate(user, today).orElseGet(
				() -> Attendance.builder().user(user).date(today).status(AttendanceStatus.IN_PROGRESS).build());
	}

	/**
	 * Students: verifying today's OTP itself marks class attendance (spec 2.1,
	 * 5.2).
	 */
	public Attendance autoMarkStudentAttendance(User user) {
		Attendance attendance = getOrCreateToday(user);
		if (attendance.getCheckInTime() == null) {
			LocalDateTime now = LocalDateTime.now();
			attendance.setCheckInTime(now);
			workPointsCalculator.applyCheckIn(attendance, user, now);
			attendance.setStatus(
					attendance.getLateMinutes() > 0 ? AttendanceStatus.PRESENT_LATE : AttendanceStatus.PRESENT_ON_TIME);
			attendance.setPoints(attendance.getLateMinutes() > 0 ? 8 : 10);
		}
		return attendanceRepository.save(attendance);
	}

	public Attendance checkIn(User user, Double lat, Double lng) {
		Attendance attendance = getOrCreateToday(user);
		if (attendance.getCheckInTime() != null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Already checked in today.");
		}

		boolean requiresGps = user.getRole() == Role.STAFF
				&& (user.getStaffType() == StaffType.DRIVER || user.getStaffType() == StaffType.INSTRUCTOR);

		if (requiresGps) {
			if (lat == null || lng == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "GPS location is required for check-in.");
			}
			boolean withinZone = geofenceService.isWithinGeofence(user.getAssignedGeofence(), lat, lng);
			if (!withinZone) {
				throw new ApiException(HttpStatus.FORBIDDEN,
						"Check-in rejected: you are outside the authorized school/training zone.");
			}
			attendance.setGeofenceValidatedCheckIn(true);
		}

		attendance.setCheckInLat(lat);
		attendance.setCheckInLng(lng);
		LocalDateTime now = LocalDateTime.now();
		attendance.setCheckInTime(now);
		workPointsCalculator.applyCheckIn(attendance, user, now);

		return attendanceRepository.save(attendance);
	}

	public Attendance checkOut(User user, Double lat, Double lng) {
		LocalDate today = LocalDate.now();
		Attendance attendance = attendanceRepository.findByUserAndDate(user, today)
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "You have not checked in today."));

		if (attendance.getCheckOutTime() != null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Already checked out today.");
		}

		boolean requiresGps = user.getRole() == Role.STAFF
				&& (user.getStaffType() == StaffType.DRIVER || user.getStaffType() == StaffType.INSTRUCTOR);

		if (requiresGps) {
			if (lat == null || lng == null) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "GPS location is required for check-out.");
			}
			boolean withinZone = geofenceService.isWithinGeofence(user.getAssignedGeofence(), lat, lng);
			if (!withinZone) {
				throw new ApiException(HttpStatus.FORBIDDEN,
						"Check-out rejected: you are outside the authorized school/training zone.");
			}
			attendance.setGeofenceValidatedCheckOut(true);
		}

		attendance.setCheckOutLat(lat);
		attendance.setCheckOutLng(lng);
		LocalDateTime now = LocalDateTime.now();
		attendance.setCheckOutTime(now);
		workPointsCalculator.applyCheckOut(attendance, user, now);

		return attendanceRepository.save(attendance);
	}

	public List<DriverStudentAttendanceDto> getStudentsForDriver(User driver) {

		validateDriver(driver);

		Long geofenceId = driver.getAssignedGeofence().getId();

		List<User> students = userRepository.findByRoleAndAssignedGeofence_Id(Role.STUDENT, geofenceId);

		LocalDate today = LocalDate.now();

		return students.stream().filter(User::isActive).map(student -> {
			var attendance = attendanceRepository.findByUserAndDate(student, today);

			return DriverStudentAttendanceDto.builder().studentId(student.getId()).studentName(student.getFullName())
					.presentToday(attendance.isPresent())
					.markedAt(attendance.map(Attendance::getCheckInTime).orElse(null))
					.status(attendance.map(Attendance::getStatus).orElse(null)).build();
		}).toList();
	}

	public DriverStudentAttendanceDto markStudentAttendance(User driver, Long studentId) {

		validateDriver(driver);

		User student = userRepository.findById(studentId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found."));

		validateStudentBelongsToDriver(driver, student);

		LocalDate today = LocalDate.now();

		Attendance attendance = attendanceRepository.findByUserAndDate(student, today).orElseGet(() -> Attendance
				.builder().user(student).date(today).status(AttendanceStatus.PRESENT_ON_TIME).points(0).build());

		if (attendance.getCheckInTime() == null) {
			attendance.setCheckInTime(LocalDateTime.now());
			attendance.setStatus(AttendanceStatus.PRESENT_ON_TIME);
			attendance.setPoints(0);
		}

		Attendance saved = attendanceRepository.save(attendance);

		return DriverStudentAttendanceDto.builder().studentId(student.getId()).studentName(student.getFullName())
				.presentToday(true).markedAt(saved.getCheckInTime()).status(saved.getStatus()).build();
	}

	private void validateDriver(User driver) {

		if (driver.getRole() != Role.STAFF || driver.getStaffType() != StaffType.DRIVER) {
			throw new ApiException(HttpStatus.FORBIDDEN, "Only drivers can mark student attendance.");
		}
		if (driver.getAssignedGeofence() == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "No location is assigned to this driver.");
		}
	}

	private void validateStudentBelongsToDriver(User driver, User student) {

		if (student.getRole() != Role.STUDENT) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "Selected user is not a student.");
		}
		if (!student.isActive()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "This student is inactive.");
		}
		if (student.getAssignedGeofence() == null
				|| !Objects.equals(student.getAssignedGeofence().getId(), driver.getAssignedGeofence().getId())) {
			throw new ApiException(HttpStatus.FORBIDDEN, "This student does not belong to your assigned location.");
		}
	}

	public List<Attendance> historyFor(User user) {
		return attendanceRepository.findByUserOrderByDateDesc(user);
	}

	public List<Attendance> forDate(LocalDate date) {
		return attendanceRepository.findByDate(date);
	}

	public List<Attendance> forUserBetween(User user, LocalDate from, LocalDate to) {
		return attendanceRepository.findByUserAndDateBetween(user, from, to);
	}

	public List<Attendance> forRange(LocalDate from, LocalDate to) {
		return attendanceRepository.findByDateBetween(from, to);
	}

	/**
	 * Marks staff who never checked out as MISSED_CHECKOUT with half points. Run
	 * nightly.
	 */
	public void closeOutMissedCheckouts(LocalDate date) {
		for (Attendance a : attendanceRepository.findByDate(date)) {
			if (a.getUser().getRole() == Role.STAFF && a.getCheckInTime() != null && a.getCheckOutTime() == null) {
				a.setStatus(AttendanceStatus.MISSED_CHECKOUT);
				a.setPoints(workPointsCalculator.missedCheckoutPoints());
				attendanceRepository.save(a);
			}
		}
	}
}
