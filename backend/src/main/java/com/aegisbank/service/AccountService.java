package com.aegisbank.service;

import com.aegisbank.dto.request.AccountApplicationRequest;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.dto.response.AccountResponse;
import com.aegisbank.dto.response.BalanceResponse;

import java.util.List;

public interface AccountService {
    AccountApplicationResponse submitApplication(AccountApplicationRequest request, String username);
    List<AccountApplicationResponse> getApplications(String username);
    AccountApplicationResponse getApplicationById(Long id, String username);
    AccountResponse getAccount(String accountNumber, String username);
    BalanceResponse getBalance(String accountNumber, String username);
    List<AccountResponse> getAccountsByUserId(Long userId, String username);
    void deleteAccount(Long id, String username);
    void freezeAccount(Long id, String username);
    void unfreezeAccount(Long id, String username);
}
