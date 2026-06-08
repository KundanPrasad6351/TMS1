package com.aegisbank.service.impl;

import com.aegisbank.config.BankingProperties;
import com.aegisbank.dto.request.AccountApplicationRequest;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.dto.response.AccountResponse;
import com.aegisbank.dto.response.BalanceResponse;
import com.aegisbank.entity.Account;
import com.aegisbank.entity.AccountApplication;
import com.aegisbank.entity.User;
import com.aegisbank.enums.AccountStatus;
import com.aegisbank.enums.AccountType;
import com.aegisbank.enums.ApplicationStatus;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.AccountNotFoundException;
import com.aegisbank.exception.InvalidTransactionException;
import com.aegisbank.exception.UnauthorizedAccessException;
import com.aegisbank.mapper.EntityMapper;
import com.aegisbank.repository.AccountApplicationRepository;
import com.aegisbank.repository.AccountRepository;
import com.aegisbank.repository.TransactionRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.repository.PinResetTokenRepository;
import com.aegisbank.service.AccountService;
import com.aegisbank.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final AccountApplicationRepository accountApplicationRepository;
    private final PinResetTokenRepository pinResetTokenRepository;
    private final EntityMapper entityMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional
    public AccountApplicationResponse submitApplication(AccountApplicationRequest request, String username) {
        User user = findUserByUsername(username);

        AccountApplication application = AccountApplication.builder()
                .user(user)
                .fullName(request.getFullName())
                .address(request.getAddress())
                .aadhaarNumber(request.getAadhaarNumber())
                .panNumber(request.getPanNumber())
                .email(request.getEmail())
                .phone(request.getPhone())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .accountType(request.getAccountType())
                .status(ApplicationStatus.PENDING)
                .build();

        AccountApplication saved = accountApplicationRepository.save(application);
        log.info("Account application submitted by user: {}, application ID: {}", username, saved.getId());
        return entityMapper.toAccountApplicationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountApplicationResponse> getApplications(String username) {
        User user = findUserByUsername(username);
        if (user.getRole() == UserRole.ADMIN) {
            return entityMapper.toAccountApplicationResponseList(accountApplicationRepository.findAll());
        } else {
            return entityMapper.toAccountApplicationResponseList(accountApplicationRepository.findByUserId(user.getId()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AccountApplicationResponse getApplicationById(Long id, String username) {
        AccountApplication app = accountApplicationRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Application not found with id: " + id));

        User user = findUserByUsername(username);
        if (!app.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Not authorized to view this application");
        }

        return entityMapper.toAccountApplicationResponse(app);
    }

    @Override
    @Transactional(readOnly = true)
    public AccountResponse getAccount(String accountNumber, String username) {
        Account account = findAccountOrThrow(accountNumber);
        authorizeAccountAccess(account, username);
        return entityMapper.toAccountResponse(account);
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceResponse getBalance(String accountNumber, String username) {
        Account account = findAccountOrThrow(accountNumber);
        authorizeAccountAccess(account, username);
        return BalanceResponse.builder()
                .accountNumber(account.getAccountNumber())
                .balance(account.getBalance())
                .currency("INR")
                .asOf(LocalDateTime.now())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByUserId(Long userId, String username) {
        User requester = findUserByUsername(username);
        if (!requester.getId().equals(userId) && requester.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Not authorized to view these accounts");
        }
        List<Account> accounts = accountRepository.findByUserId(userId).stream()
                .filter(a -> a.getStatus() != AccountStatus.CLOSED)
                .toList();
        return entityMapper.toAccountResponseList(accounts);
    }

    @Override
    @Transactional
    public void deleteAccount(Long id, String username) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + id));

        User user = findUserByUsername(username);
        if (user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Only admin can permanently delete accounts");
        }

        if (account.getBalance().compareTo(BigDecimal.ZERO) > 0) {
            throw new InvalidTransactionException("Account with remaining balance cannot be deleted.");
        }

        if (transactionRepository.hasPendingTransactions(account.getAccountNumber())) {
            throw new InvalidTransactionException("Account with pending transactions cannot be closed.");
        }

        // To support permanent delete, disassociate transactions
        transactionRepository.findByAccountNumber(account.getAccountNumber()).forEach(txn -> {
            if (txn.getSenderAccount() != null && txn.getSenderAccount().getId().equals(id)) {
                txn.setSenderAccount(null);
            }
            if (txn.getReceiverAccount() != null && txn.getReceiverAccount().getId().equals(id)) {
                txn.setReceiverAccount(null);
            }
            transactionRepository.save(txn);
        });

        // Delete associated PIN tokens
        pinResetTokenRepository.findByAccountIdAndUsedFalse(id).ifPresent(pinResetTokenRepository::delete);

        log.info("[AUDIT LOG] Admin Username: {} | Action: Account Closure | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                username, account.getAccountNumber(), LocalDateTime.now());

        accountRepository.delete(account);
        log.info("Account permanently deleted: {} by admin={}", account.getAccountNumber(), username);
    }

    @Override
    @Transactional
    public void freezeAccount(Long id, String username) {
        User user = findUserByUsername(username);
        if (user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Only admin can freeze accounts");
        }

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + id));

        account.setStatus(AccountStatus.FROZEN);
        accountRepository.save(account);

        log.info("[AUDIT LOG] Admin Username: {} | Action: Account Freeze | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                username, account.getAccountNumber(), LocalDateTime.now());

        log.info("Account frozen: {} by admin={}", account.getAccountNumber(), username);
    }

    @Override
    @Transactional
    public void unfreezeAccount(Long id, String username) {
        User user = findUserByUsername(username);
        if (user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Only admin can unfreeze accounts");
        }

        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + id));

        account.setStatus(AccountStatus.ACTIVE);
        accountRepository.save(account);

        log.info("[AUDIT LOG] Admin Username: {} | Action: Account Unfreeze | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                username, account.getAccountNumber(), LocalDateTime.now());

        log.info("Account unfrozen: {} by admin={}", account.getAccountNumber(), username);
    }

    private Account findAccountOrThrow(String accountNumber) {
        String cleanAccountNumber = accountNumber.trim().toUpperCase();
        return accountRepository.findByAccountNumber(cleanAccountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + cleanAccountNumber));
    }

    private User findUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new AccountNotFoundException("User not found: " + username));
    }

    private void authorizeAccountAccess(Account account, String username) {
        User user = findUserByUsername(username);
        if (!account.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Not authorized to access this account");
        }
    }
}
