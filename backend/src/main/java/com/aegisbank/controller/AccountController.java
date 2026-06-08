package com.aegisbank.controller;

import com.aegisbank.dto.ApiResponse;
import com.aegisbank.dto.request.AccountApplicationRequest;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.dto.response.AccountResponse;
import com.aegisbank.dto.response.BalanceResponse;
import com.aegisbank.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
@Tag(name = "Accounts", description = "Account management and application APIs")
@SecurityRequirement(name = "Bearer Authentication")
public class AccountController {

    private final AccountService accountService;

    @PostMapping("/apply")
    @Operation(summary = "Submit a new bank account application")
    public ResponseEntity<ApiResponse<AccountApplicationResponse>> applyForAccount(
            @Valid @RequestBody AccountApplicationRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        AccountApplicationResponse response = accountService.submitApplication(request, userDetails.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Account application submitted successfully", response));
    }

    @GetMapping("/applications")
    @Operation(summary = "Get submitted account applications")
    public ResponseEntity<ApiResponse<List<AccountApplicationResponse>>> getApplications(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                accountService.getApplications(userDetails.getUsername())));
    }

    @GetMapping("/applications/{id}")
    @Operation(summary = "Get application details by ID")
    public ResponseEntity<ApiResponse<AccountApplicationResponse>> getApplicationById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                accountService.getApplicationById(id, userDetails.getUsername())));
    }

    @GetMapping("/{accountNumber}")
    @Operation(summary = "Get account details by account number")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccount(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                accountService.getAccount(accountNumber, userDetails.getUsername())));
    }

    @GetMapping("/balance/{accountNumber}")
    @Operation(summary = "Get current account balance")
    public ResponseEntity<ApiResponse<BalanceResponse>> getBalance(
            @PathVariable String accountNumber,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                accountService.getBalance(accountNumber, userDetails.getUsername())));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get all active accounts for a user")
    public ResponseEntity<ApiResponse<List<AccountResponse>>> getUserAccounts(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.success(
                accountService.getAccountsByUserId(userId, userDetails.getUsername())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Permanently delete a bank account (Admin only)")
    public ResponseEntity<ApiResponse<Void>> deleteAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        accountService.deleteAccount(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Account permanently deleted successfully", null));
    }

    @PutMapping("/freeze/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Freeze a bank account (Admin only)")
    public ResponseEntity<ApiResponse<Void>> freezeAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        accountService.freezeAccount(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Account frozen successfully", null));
    }

    @PutMapping("/unfreeze/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Unfreeze a bank account (Admin only)")
    public ResponseEntity<ApiResponse<Void>> unfreezeAccount(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        accountService.unfreezeAccount(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Account unfrozen successfully", null));
    }
}
