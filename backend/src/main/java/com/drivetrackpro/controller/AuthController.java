package com.drivetrackpro.controller;

import com.drivetrackpro.dto.AuthResponse;
import com.drivetrackpro.dto.RequestOtpRequest;
import com.drivetrackpro.dto.VerifyOtpRequest;
import com.drivetrackpro.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/request-otp")
    public ResponseEntity<Map<String, Object>> requestOtp(@Valid @RequestBody RequestOtpRequest req) {
        AuthService.OtpRequestResult result = authService.requestOtp(req.getPhone());

        Map<String, Object> body = new HashMap<>();
        body.put("message", "OTP sent successfully via SMS.");
        body.put("expiryMinutes", result.expiryMinutes());
        // DEV-ONLY: exposes OTP so the app can be tested locally without a paid SMS provider.
        // Disable via app.otp.expose-in-response=false once a real provider (Twilio etc.) is wired up.
        if (result.exposeOtp()) {
            body.put("devOtp", result.otpCode());
        }
        return ResponseEntity.ok(body);
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest req) {
        return ResponseEntity.ok(authService.verifyOtp(req.getPhone(), req.getOtp()));
    }
}
