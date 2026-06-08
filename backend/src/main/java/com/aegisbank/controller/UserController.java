package com.aegisbank.controller;

import com.aegisbank.dto.ApiResponse;
import com.aegisbank.dto.request.ChangePasswordRequest;
import com.aegisbank.dto.request.UserProfileRequest;
import com.aegisbank.dto.request.ChangeTransactionPinRequest;
import com.aegisbank.dto.request.ForgotTransactionPinRequest;
import com.aegisbank.dto.request.ResetTransactionPinRequest;
import com.aegisbank.dto.response.UserProfileResponse;
import com.aegisbank.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "User profile and security settings APIs")
@SecurityRequirement(name = "Bearer Authentication")
public class UserController {

    private final UserService userService;

    @GetMapping("/profile")
    @Operation(summary = "Get current user profile details")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserProfile(
            @AuthenticationPrincipal UserDetails userDetails) {
        UserProfileResponse response = userService.getUserProfile(userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Profile retrieved successfully", response));
    }

    @GetMapping("/profile/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user profile details by ID (Admin only)")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserProfileById(
            @PathVariable Long userId) {
        UserProfileResponse response = userService.getUserProfileById(userId);
        return ResponseEntity.ok(ApiResponse.success("Profile retrieved successfully", response));
    }

    @PutMapping("/profile")
    @Operation(summary = "Update user profile email and phone number")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateUserProfile(
            @Valid @RequestBody UserProfileRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        UserProfileResponse response = userService.updateUserProfile(request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Profile updated successfully", response));
    }

    @PutMapping("/profile/admin/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin update of user profile details (Admin only)")
    public ResponseEntity<ApiResponse<UserProfileResponse>> adminUpdateUserProfile(
            @PathVariable Long userId,
            @Valid @RequestBody UserProfileRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        UserProfileResponse response = userService.adminUpdateUserProfile(userId, request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("User profile updated by admin successfully", response));
    }

    @PutMapping("/change-password")
    @Operation(summary = "Change user password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        userService.changePassword(request, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully", null));
    }

    @PutMapping("/change-transaction-pin")
    @Operation(summary = "Change transaction PIN for an account")
    public ResponseEntity<ApiResponse<Void>> changeTransactionPin(
            @Valid @RequestBody ChangeTransactionPinRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        if (!request.getNewPin().equals(request.getConfirmPin())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("New PIN and Confirm PIN must match"));
        }
        userService.changeTransactionPin(request.getAccountNumber(), request.getOldPin(), request.getNewPin(), userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Transaction PIN updated successfully", null));
    }

    @PostMapping("/forgot-transaction-pin")
    @Operation(summary = "Identity check to initiate transaction PIN reset")
    public ResponseEntity<ApiResponse<String>> forgotTransactionPin(
            @Valid @RequestBody ForgotTransactionPinRequest request) {
        String msg = userService.forgotTransactionPin(request.getEmail(), request.getPhone(), request.getAccountNumber());
        return ResponseEntity.ok(ApiResponse.success(msg, null));
    }

    @PostMapping("/reset-transaction-pin")
    @Operation(summary = "Reset transaction PIN using secure token")
    public ResponseEntity<ApiResponse<Void>> resetTransactionPin(
            @Valid @RequestBody ResetTransactionPinRequest request) {
        if (!request.getNewPin().equals(request.getConfirmPin())) {
            return ResponseEntity.badRequest().body(ApiResponse.error("PIN values must match"));
        }
        userService.resetTransactionPin(request.getToken(), request.getNewPin());
        return ResponseEntity.ok(ApiResponse.success("Transaction PIN reset successfully", null));
    }
}
