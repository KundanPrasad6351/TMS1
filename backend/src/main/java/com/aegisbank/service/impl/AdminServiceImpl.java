package com.aegisbank.service.impl;

import com.aegisbank.dto.response.AdminDashboardStatsResponse;
import com.aegisbank.dto.response.AccountApplicationResponse;
import com.aegisbank.dto.response.TransactionResponse;
import com.aegisbank.dto.response.UserResponse;
import com.aegisbank.entity.Account;
import com.aegisbank.entity.AccountApplication;
import com.aegisbank.entity.User;
import com.aegisbank.enums.AccountStatus;
import com.aegisbank.enums.ApplicationStatus;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.AccountNotFoundException;
import com.aegisbank.exception.InvalidTransactionException;
import com.aegisbank.mapper.EntityMapper;
import com.aegisbank.repository.AccountApplicationRepository;
import com.aegisbank.repository.AccountRepository;
import com.aegisbank.repository.TransactionRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.service.AdminService;
import com.aegisbank.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final AccountApplicationRepository accountApplicationRepository;
    private final EntityMapper entityMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        log.info("Admin fetching all users");
        return entityMapper.toUserResponseList(userRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllTransactions() {
        log.info("Admin fetching all transactions");
        return entityMapper.toTransactionResponseList(
                transactionRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 500)).getContent());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountApplicationResponse> getAllApplications() {
        log.info("Admin fetching all applications");
        return entityMapper.toAccountApplicationResponseList(accountApplicationRepository.findAll());
    }

    @Override
    @Transactional
    public AccountApplicationResponse approveApplication(Long id, String adminUsername) {
        AccountApplication app = accountApplicationRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Application not found with id: " + id));

        if (app.getStatus() != ApplicationStatus.PENDING) {
            throw new InvalidTransactionException("Only pending applications can be approved");
        }

        User admin = userRepository.findByUsername(adminUsername)
                .or(() -> userRepository.findByEmail(adminUsername))
                .orElseThrow(() -> new AccountNotFoundException("Admin not found"));

        app.setStatus(ApplicationStatus.APPROVED);
        app.setReviewedBy(admin.getId());
        app.setReviewedAt(LocalDateTime.now());
        app.setRemarks("Approved by admin " + admin.getUsername());
        accountApplicationRepository.save(app);

        // Copy profile and KYC details from application to user record
        User user = app.getUser();
        user.setFullName(app.getFullName());
        user.setAddress(app.getAddress());
        user.setAadhaarNumber(app.getAadhaarNumber());
        user.setPanNumber(app.getPanNumber());
        user.setDateOfBirth(app.getDateOfBirth());
        user.setGender(app.getGender());
        userRepository.save(user);

        // Generate unique 14-digit Account Number
        String accountNumber;
        do {
            accountNumber = generate14DigitAccountNumber();
        } while (accountRepository.existsByAccountNumber(accountNumber));

        // Generate 4-digit PIN
        String rawPin = generate4DigitPin();

        // Create Account
        Account account = Account.builder()
                .accountNumber(accountNumber)
                .accountType(app.getAccountType())
                .balance(BigDecimal.ZERO)
                .transactionPinHash(passwordEncoder.encode(rawPin))
                .status(AccountStatus.ACTIVE)
                .user(user)
                .build();
        accountRepository.save(account);

        log.info("[AUDIT LOG] Admin Username: {} | Action: Application Approval | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                adminUsername, accountNumber, LocalDateTime.now());

        log.info("Admin approved application ID: {} for user: {}. Account created: {}", 
                id, user.getUsername(), accountNumber);

        // Send Simulated Email
        emailService.sendApplicationApprovedEmail(
                user.getEmail(), 
                user.getFullName(), 
                accountNumber, 
                app.getAccountType().name(), 
                rawPin
        );

        return entityMapper.toAccountApplicationResponse(app);
    }

    @Override
    @Transactional
    public AccountApplicationResponse rejectApplication(Long id, String remarks, String adminUsername) {
        AccountApplication app = accountApplicationRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Application not found with id: " + id));

        if (app.getStatus() != ApplicationStatus.PENDING) {
            throw new InvalidTransactionException("Only pending applications can be rejected");
        }

        User admin = userRepository.findByUsername(adminUsername)
                .or(() -> userRepository.findByEmail(adminUsername))
                .orElseThrow(() -> new AccountNotFoundException("Admin not found"));

        app.setStatus(ApplicationStatus.REJECTED);
        app.setReviewedBy(admin.getId());
        app.setReviewedAt(LocalDateTime.now());
        app.setRemarks(remarks);
        accountApplicationRepository.save(app);

        log.info("[AUDIT LOG] Admin Username: {} | Action: Application Rejection | Target Account: N/A | Timestamp: {} | Status: REJECTED",
                adminUsername, LocalDateTime.now());

        log.info("Admin rejected application ID: {} for user: {} with remarks: {}", 
                id, app.getUser().getUsername(), remarks);

        // Send Simulated Email
        emailService.sendApplicationRejectedEmail(app.getEmail(), app.getFullName(), remarks);

        return entityMapper.toAccountApplicationResponse(app);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardStatsResponse getDashboardStats() {
        long totalUsers = userRepository.countByRole(UserRole.USER);
        long totalActive = accountRepository.countByStatus(AccountStatus.ACTIVE);
        long totalFrozen = accountRepository.countByStatus(AccountStatus.FROZEN);
        long totalPending = accountApplicationRepository.countByStatus(ApplicationStatus.PENDING);

        return AdminDashboardStatsResponse.builder()
                .totalRegisteredUsers(totalUsers)
                .totalActiveAccounts(totalActive)
                .totalFrozenAccounts(totalFrozen)
                .totalPendingApplications(totalPending)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByAccountNumber(String accountNumber) {
        String cleanAccNum = accountNumber.trim().toUpperCase();
        Account account = accountRepository.findByAccountNumber(cleanAccNum)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + cleanAccNum));
        return entityMapper.toUserResponse(account.getUser());
    }

    @Override
    public void logAccess(String accountNumber, String targetUsername, String adminUsername) {
        String target = (accountNumber != null && !accountNumber.isEmpty()) ? accountNumber : (targetUsername != null ? targetUsername : "N/A");
        log.info("[AUDIT LOG] Admin Username: {} | Action: Account Access | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                adminUsername, target, LocalDateTime.now());
    }

    private String generate14DigitAccountNumber() {
        long number = (long) (Math.random() * 9_000_000_000_000L) + 1_000_000_000_000L;
        return "9" + String.valueOf(number).substring(0, 13);
    }

    private String generate4DigitPin() {
        int pin = (int) (Math.random() * 9000) + 1000;
        return String.valueOf(pin);
    }
}
