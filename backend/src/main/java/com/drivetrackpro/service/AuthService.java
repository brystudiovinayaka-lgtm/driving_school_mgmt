package com.drivetrackpro.service;

import com.drivetrackpro.dto.AuthResponse;
import com.drivetrackpro.dto.UserDto;
import com.drivetrackpro.entity.OtpToken;
import com.drivetrackpro.entity.User;
import com.drivetrackpro.exception.ApiException;
import com.drivetrackpro.repository.UserRepository;
import com.drivetrackpro.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final UserRepository userRepository;
	private final OtpService otpService;
	private final JwtUtil jwtUtil;
	private final AttendanceService attendanceService;

	public record OtpRequestResult(boolean exposeOtp, String otpCode, int expiryMinutes) {
	}

	public OtpRequestResult requestOtp(String phone) {
		User user = userRepository.findByPhone(phone).orElseThrow(
				() -> new ApiException(HttpStatus.NOT_FOUND, "No account registered with this phone number"));

		if (user.getRole() == com.drivetrackpro.entity.Role.STUDENT) {
			throw new ApiException(HttpStatus.FORBIDDEN,
					"Student login is disabled. Attendance is marked by the assigned driver.");
		}

		if (!user.isActive()) {
			throw new ApiException(HttpStatus.FORBIDDEN, "This account has been deactivated. Contact admin.");
		}

		OtpToken token = otpService.generateAndSend(user);
		return new OtpRequestResult(otpService.isExposeInResponse(), token.getCode(),
				(int) java.time.Duration.between(token.getGeneratedAt(), token.getExpiresAt()).toMinutes());
	}

	public AuthResponse verifyOtp(String phone, String code) {
		User user = userRepository.findByPhone(phone).orElseThrow(
				() -> new ApiException(HttpStatus.NOT_FOUND, "No account registered with this phone number"));

		if (user.getRole() == com.drivetrackpro.entity.Role.STUDENT) {
			throw new ApiException(HttpStatus.FORBIDDEN,
					"Student login is disabled. Attendance is marked by the assigned driver.");
		}
		otpService.verify(user, code);

		// For students, a verified daily OTP itself marks class attendance (per spec
		// section 2.1 / 5.2)
		if (user.getRole() == com.drivetrackpro.entity.Role.STUDENT) {
			attendanceService.autoMarkStudentAttendance(user);
		}
		String token = jwtUtil.generateToken(user.getPhone(), user.getId(), user.getRole().name());
		return new AuthResponse(token, UserDto.from(user));
	}
}
