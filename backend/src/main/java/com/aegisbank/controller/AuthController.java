package com.aegisbank.controller;

import com.aegisbank.dto.ApiResponse;
import com.aegisbank.dto.request.LoginRequest;
import com.aegisbank.dto.request.RegisterRequest;
import com.aegisbank.dto.request.ForgotPasswordVerifyRequest;
import com.aegisbank.dto.request.ForgotPasswordResetRequest;
import com.aegisbank.dto.response.AuthResponse;
import com.aegisbank.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration, login, and password reset APIs")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Registration successful", response));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and receive JWT token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    @PostMapping("/forgot-password/verify")
    @Operation(summary = "Step 1: Verify identity by email and phone number")
    public ResponseEntity<ApiResponse<Boolean>> verifyIdentity(
            @Valid @RequestBody ForgotPasswordVerifyRequest request) {
        boolean verified = authService.verifyIdentity(request.getEmail(), request.getPhone());
        return ResponseEntity.ok(ApiResponse.success("Identity verified successfully", verified));
    }

    @PostMapping("/forgot-password/send-email")
    @Operation(summary = "Step 2: Send password reset token email")
    public ResponseEntity<ApiResponse<String>> sendResetEmail(
            @Valid @RequestBody ForgotPasswordVerifyRequest request) {
        String msg = authService.sendResetEmail(request.getEmail(), request.getPhone());
        return ResponseEntity.ok(ApiResponse.success(msg, null));
    }

    @PostMapping("/forgot-password/reset")
    @Operation(summary = "Step 3: Reset password using token")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ForgotPasswordResetRequest request) {
        authService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully", null));
    }
}
