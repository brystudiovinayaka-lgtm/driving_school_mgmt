package com.drivetrackpro.service;

import com.drivetrackpro.entity.OtpToken;
import com.drivetrackpro.entity.User;
import com.drivetrackpro.exception.ApiException;
import com.drivetrackpro.repository.OtpTokenRepository;
import com.drivetrackpro.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Simulates the "Daily OTP Authentication System" described in the spec:
 * - generates a random numeric OTP per user
 * - "delivers" it via SMS/Email/WhatsApp (in this local/dev build, delivery is simulated:
 *   the OTP is logged to the server console and, if app.otp.expose-in-response=true,
 *   also returned in the API response so the app is testable without a paid SMS provider).
 * - enforces single-use, time-bound expiry, and lockout after repeated failures,
 *   matching section 3.4 "Security Measures" of the product spec.
 *
 * To go to production: plug a real provider (Twilio/MessageBird) into `deliver()`
 * and set app.otp.expose-in-response=false.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private final OtpTokenRepository otpTokenRepository;
    private final UserRepository userRepository;

    @Value("${app.otp.length}")
    private int otpLength;

    @Value("${app.otp.expiry-minutes}")
    private int expiryMinutes;

    @Value("${app.otp.max-attempts}")
    private int maxAttempts;

    @Value("${app.otp.lockout-minutes}")
    private int lockoutMinutes;

    @Value("${app.otp.expose-in-response}")
    private boolean exposeInResponse;

    private final SecureRandom random = new SecureRandom();

    public boolean isExposeInResponse() {
        return exposeInResponse;
    }

	public OtpToken generateAndSend(User user) {
        if (user.isLocked()) {
            throw new ApiException(HttpStatus.LOCKED,
                    "Account temporarily locked due to repeated failed OTP attempts. Try again later.");
        }
        String code = String.format("%0" + otpLength + "d", random.nextInt((int) Math.pow(10, otpLength)));
        LocalDateTime now = LocalDateTime.now();

        OtpToken token = OtpToken.builder()
                .user(user)
                .code(code)
                .generatedAt(now)
                .expiresAt(now.plusMinutes(expiryMinutes))
                .used(false)
                .deliveryChannel("SMS")
                .deliveryStatus("DELIVERED")
                .build();

        otpTokenRepository.save(token);
        deliver(user, code);
        return token;
    }

    /** Simulated multi-channel delivery (SMS primary / Email secondary / in-app tertiary). */
    private void deliver(User user, String code) {
        log.info("==================================================================");
        log.info(" [SIMULATED SMS/OTP DELIVERY] To: {} ({})  OTP CODE: {}  (valid {} min)",
                user.getFullName(), user.getPhone(), code, expiryMinutes);
        log.info("==================================================================");
    }

    public void verify(User user, String submittedCode) {
        if (user.isLocked()) {
            throw new ApiException(HttpStatus.LOCKED,
                    "Account temporarily locked due to repeated failed OTP attempts. Try again later.");
        }
        OtpToken token = otpTokenRepository.findTopByUserAndUsedFalseOrderByGeneratedAtDesc(user)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "No active OTP found. Please request a new one."));
        if (token.isUsed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP already used. Please request a new one.");
        }
        if (LocalDateTime.now().isAfter(token.getExpiresAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP expired. Please request a new one.");
        }
        if (!token.getCode().equals(submittedCode)) {
            registerFailedAttempt(user);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Incorrect OTP.");
        }
        token.setUsed(true);
        otpTokenRepository.save(token);

        user.setFailedOtpAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);
    }

    private void registerFailedAttempt(User user) {
        int attempts = user.getFailedOtpAttempts() + 1;
        user.setFailedOtpAttempts(attempts);
        if (attempts >= maxAttempts) {
            user.setLockedUntil(LocalDateTime.now().plusMinutes(lockoutMinutes));
            user.setFailedOtpAttempts(0);
        }
        userRepository.save(user);
    }

    public List<OtpToken> recentLogs() {
        return otpTokenRepository.findTop50ByOrderByGeneratedAtDesc();
    }
}
