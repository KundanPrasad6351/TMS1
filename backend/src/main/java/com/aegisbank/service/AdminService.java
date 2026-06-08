package com.aegisbank.service;

import com.aegisbank.dto.response.AdminDashboardStatsResponse;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.dto.response.TransactionResponse;
import com.aegisbank.dto.response.UserResponse;

import java.util.List;

public interface AdminService {
    List<UserResponse> getAllUsers();
    List<TransactionResponse> getAllTransactions();
    List<AccountApplicationResponse> getAllApplications();
    AccountApplicationResponse approveApplication(Long id, String adminUsername);
    AccountApplicationResponse rejectApplication(Long id, String remarks, String adminUsername);
    AdminDashboardStatsResponse getDashboardStats();
    UserResponse getUserByAccountNumber(String accountNumber);
    void logAccess(String accountNumber, String targetUsername, String adminUsername);
}
