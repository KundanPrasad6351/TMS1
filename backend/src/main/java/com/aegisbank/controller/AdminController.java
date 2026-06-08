package com.aegisbank.controller;

import com.aegisbank.dto.ApiResponse;
import com.aegisbank.dto.response.AdminDashboardStatsResponse;
import com.aegisbank.dto.request.RejectApplicationRequest;
import com.aegisbank.dto.request.LogAccessRequest;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.dto.response.TransactionResponse;
import com.aegisbank.dto.response.UserResponse;
import com.aegisbank.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "Admin", description = "Administrative monitoring and approval APIs")
@SecurityRequirement(name = "Bearer Authentication")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    @Operation(summary = "List all registered users (Admin only)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllUsers()));
    }

    @GetMapping("/transactions")
    @Operation(summary = "List all system transactions (Admin only)")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getAllTransactions() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllTransactions()));
    }

    @GetMapping("/applications")
    @Operation(summary = "List all bank account applications (Admin only)")
    public ResponseEntity<ApiResponse<List<AccountApplicationResponse>>> getAllApplications() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getAllApplications()));
    }

    @PostMapping("/applications/{id}/approve")
    @Operation(summary = "Approve a pending account application (Admin only)")
    public ResponseEntity<ApiResponse<AccountApplicationResponse>> approveApplication(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        AccountApplicationResponse response = adminService.approveApplication(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Application approved successfully", response));
    }

    @PostMapping("/applications/{id}/reject")
    @Operation(summary = "Reject a pending account application (Admin only)")
    public ResponseEntity<ApiResponse<AccountApplicationResponse>> rejectApplication(
            @PathVariable Long id,
            @Valid @RequestBody RejectApplicationRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        AccountApplicationResponse response = adminService.rejectApplication(id, request.getRemarks(), userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Application rejected successfully", response));
    }

    @GetMapping("/stats")
    @Operation(summary = "Get administrative dashboard statistics (Admin only)")
    public ResponseEntity<ApiResponse<AdminDashboardStatsResponse>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.success(adminService.getDashboardStats()));
    }

    @GetMapping("/users/search")
    @Operation(summary = "Search user by 14-digit account number (Admin only)")
    public ResponseEntity<ApiResponse<UserResponse>> searchUserByAccountNumber(
            @RequestParam String accountNumber) {
        return ResponseEntity.ok(ApiResponse.success(adminService.getUserByAccountNumber(accountNumber)));
    }

    @PostMapping("/log-access")
    @Operation(summary = "Log admin account access audit event")
    public ResponseEntity<ApiResponse<Void>> logAccess(
            @RequestBody LogAccessRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        adminService.logAccess(request.getAccountNumber(), request.getUsername(), userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Access logged successfully", null));
    }
}
