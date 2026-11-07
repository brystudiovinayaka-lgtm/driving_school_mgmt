package com.drivetrackpro.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.drivetrackpro.dto.AttendanceDto;
import com.drivetrackpro.dto.CheckInOutRequest;
import com.drivetrackpro.dto.DriverStudentAttendanceDto;
import com.drivetrackpro.entity.Attendance;
import com.drivetrackpro.security.UserPrincipal;
import com.drivetrackpro.service.AttendanceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

	private final AttendanceService attendanceService;

	@PostMapping("/check-in")
	public AttendanceDto checkIn(@AuthenticationPrincipal UserPrincipal principal,
			@RequestBody(required = false) CheckInOutRequest req) {
		Double lat = req != null ? req.getLatitude() : null;
		Double lng = req != null ? req.getLongitude() : null;
		Attendance a = attendanceService.checkIn(principal.getUser(), lat, lng);
		return AttendanceDto.from(a);
	}

	@PostMapping("/check-out")
	public AttendanceDto checkOut(@AuthenticationPrincipal UserPrincipal principal,
			@RequestBody(required = false) CheckInOutRequest req) {
		Double lat = req != null ? req.getLatitude() : null;
		Double lng = req != null ? req.getLongitude() : null;
		Attendance a = attendanceService.checkOut(principal.getUser(), lat, lng);
		return AttendanceDto.from(a);
	}

	@GetMapping("/driver/students")
	public List<DriverStudentAttendanceDto> driverStudents(@AuthenticationPrincipal UserPrincipal principal) {
		return attendanceService.getStudentsForDriver(principal.getUser());
	}

	@PostMapping("/driver/students/{studentId}/attendance")
	public DriverStudentAttendanceDto markStudentAttendance(@AuthenticationPrincipal UserPrincipal principal,
			@PathVariable Long studentId) {
		return attendanceService.markStudentAttendance(principal.getUser(), studentId);
	}

	@GetMapping("/me")
	public List<AttendanceDto> myHistory(@AuthenticationPrincipal UserPrincipal principal) {
		return attendanceService.historyFor(principal.getUser()).stream().map(AttendanceDto::from).toList();
	}
}
