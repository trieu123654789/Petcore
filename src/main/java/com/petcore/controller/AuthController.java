package com.petcore.controller;

import com.petcore.dto.request.LoginRequest;
import com.petcore.dto.request.RegisterRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.dto.response.LoginResponse;
import com.petcore.service.AuthService;
import com.petcore.service.ForgotPasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final ForgotPasswordService forgotPasswordService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<LoginResponse>> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.ok(authService.register(req));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        if (email == null || email.isBlank()) {
            return ResponseEntity.ok(ApiResponse.error("Vui lòng nhập email."));
        }
        String message = forgotPasswordService.sendResetPasswordEmail(email.trim());
        return ResponseEntity.ok(ApiResponse.ok(message, null));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        String newPassword = request.get("newPassword");

        if (token == null || token.isBlank()) {
            return ResponseEntity.ok(ApiResponse.error("Token không hợp lệ."));
        }
        if (newPassword == null || newPassword.length() < 6) {
            return ResponseEntity.ok(ApiResponse.error("Mật khẩu phải có ít nhất 6 ký tự."));
        }

        String message = forgotPasswordService.resetPassword(token, newPassword);
        if (message.contains("thành công")) {
            return ResponseEntity.ok(ApiResponse.ok(message, null));
        } else {
            return ResponseEntity.ok(ApiResponse.error(message));
        }
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<LoginResponse>> refreshToken(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        if (refreshToken == null || refreshToken.isBlank()) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Refresh token không hợp lệ"));
        }
        return ResponseEntity.ok(authService.refreshToken(refreshToken));
    }
}
