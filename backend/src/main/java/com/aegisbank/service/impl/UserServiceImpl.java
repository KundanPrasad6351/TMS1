package com.aegisbank.service.impl;

import com.aegisbank.dto.request.ChangePasswordRequest;
import com.aegisbank.dto.request.UserProfileRequest;
import com.aegisbank.dto.response.UserProfileResponse;
import com.aegisbank.entity.Account;
import com.aegisbank.entity.PinResetToken;
import com.aegisbank.entity.User;
import com.aegisbank.enums.AccountStatus;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.AccountNotFoundException;
import com.aegisbank.exception.DuplicateResourceException;
import com.aegisbank.exception.InvalidTransactionException;
import com.aegisbank.exception.UnauthorizedAccessException;
import com.aegisbank.repository.AccountRepository;
import com.aegisbank.repository.PinResetTokenRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.service.EmailService;
import com.aegisbank.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PinResetTokenRepository pinResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getUserProfile(String username) {
        User user = findUserByUsername(username);
        return buildProfileResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getUserProfileById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AccountNotFoundException("User not found with id: " + userId));
        return buildProfileResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateUserProfile(UserProfileRequest request, String username) {
        User user = findUserByUsername(username);

        // Standard users can only update Email and Phone
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty() && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new DuplicateResourceException("Email already registered by another user");
            }
            user.setEmail(request.getEmail());
        }

        if (request.getPhone() != null && !request.getPhone().trim().isEmpty() && !request.getPhone().equals(user.getPhone())) {
            if (userRepository.existsByPhone(request.getPhone())) {
                throw new DuplicateResourceException("Phone number already registered by another user");
            }
            user.setPhone(request.getPhone());
        }

        User saved = userRepository.save(user);
        log.info("User profile updated for user: {}", username);
        return buildProfileResponse(saved);
    }

    @Override
    @Transactional
    public UserProfileResponse adminUpdateUserProfile(Long userId, UserProfileRequest request, String adminUsername) {
        User admin = findUserByUsername(adminUsername);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Only admin can perform this operation");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AccountNotFoundException("User not found with id: " + userId));

        // Admin can update all fields
        if (request.getUsername() != null && !request.getUsername().trim().isEmpty() && !request.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsername(request.getUsername())) {
                throw new DuplicateResourceException("Username already in use");
            }
            user.setUsername(request.getUsername());
        }

        if (request.getFullName() != null && !request.getFullName().trim().isEmpty()) {
            user.setFullName(request.getFullName());
        }

        if (request.getDateOfBirth() != null) {
            user.setDateOfBirth(request.getDateOfBirth());
        }

        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty() && !request.getEmail().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail())) {
                throw new DuplicateResourceException("Email already in use");
            }
            user.setEmail(request.getEmail());
        }

        if (request.getPhone() != null && !request.getPhone().trim().isEmpty() && !request.getPhone().equals(user.getPhone())) {
            if (userRepository.existsByPhone(request.getPhone())) {
                throw new DuplicateResourceException("Phone number already in use");
            }
            user.setPhone(request.getPhone());
        }

        if (request.getAddress() != null) {
            user.setAddress(request.getAddress());
        }

        if (request.getAadhaarNumber() != null && !request.getAadhaarNumber().trim().isEmpty()) {
            user.setAadhaarNumber(request.getAadhaarNumber());
        }

        if (request.getPanNumber() != null && !request.getPanNumber().trim().isEmpty()) {
            user.setPanNumber(request.getPanNumber());
        }

        User saved = userRepository.save(user);

        List<Account> accounts = accountRepository.findByUserId(userId);
        String targetAcc = (accounts != null && !accounts.isEmpty()) ? accounts.get(0).getAccountNumber() : "N/A";
        log.info("[AUDIT LOG] Admin Username: {} | Action: Profile Update | Target Account: {} | Timestamp: {} | Status: SUCCESS",
                adminUsername, targetAcc, LocalDateTime.now());

        log.info("Admin updated profile of user ID: {}", userId);
        return buildProfileResponse(saved);
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request, String username) {
        User user = findUserByUsername(username);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new InvalidTransactionException("Current password does not match");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        emailService.sendPasswordChangedEmail(user.getEmail());
        log.info("Password changed successfully for user: {}", username);
    }

    @Override
    @Transactional
    public void changeTransactionPin(String accountNumber, String oldPin, String newPin, String username) {
        Account account = accountRepository.findByAccountNumber(accountNumber.trim().toUpperCase())
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));

        User user = findUserByUsername(username);
        if (!account.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedAccessException("Not authorized to change this account's PIN");
        }

        if (!passwordEncoder.matches(oldPin, account.getTransactionPinHash())) {
            throw new InvalidTransactionException("Old transaction PIN is incorrect");
        }

        validatePin(newPin);

        account.setTransactionPinHash(passwordEncoder.encode(newPin));
        accountRepository.save(account);

        emailService.sendPinChangedEmail(account.getUser().getEmail(), account.getAccountNumber());
        log.info("Transaction PIN successfully changed for account: {}", account.getAccountNumber());
    }

    @Override
    @Transactional
    public String forgotTransactionPin(String email, String phone, String accountNumber) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidTransactionException("Email not found"));

        if (!user.getPhone().equals(phone.trim())) {
            throw new InvalidTransactionException("Phone number does not match");
        }

        Account account = accountRepository.findByAccountNumber(accountNumber.trim().toUpperCase())
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountNumber));

        if (!account.getUser().getId().equals(user.getId())) {
            throw new InvalidTransactionException("Selected account does not belong to this user");
        }

        String token = UUID.randomUUID().toString();

        // Invalidate old tokens
        pinResetTokenRepository.findByAccountIdAndUsedFalse(account.getId())
                .ifPresent(t -> {
                    t.setUsed(true);
                    pinResetTokenRepository.save(t);
                });

        PinResetToken resetToken = PinResetToken.builder()
                .account(account)
                .token(token)
                .expiryTime(LocalDateTime.now().plusMinutes(15))
                .used(false)
                .build();
        pinResetTokenRepository.save(resetToken);

        emailService.sendPinResetEmail(user.getEmail(), token, account.getAccountNumber());
        return "Transaction PIN reset email sent successfully";
    }

    @Override
    @Transactional
    public void resetTransactionPin(String token, String newPin) {
        PinResetToken resetToken = pinResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTransactionException("Invalid or expired reset token"));

        if (resetToken.isUsed()) {
            throw new InvalidTransactionException("Token has already been used");
        }
        if (resetToken.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new InvalidTransactionException("Token has expired");
        }

        validatePin(newPin);

        Account account = resetToken.getAccount();
        account.setTransactionPinHash(passwordEncoder.encode(newPin));
        accountRepository.save(account);

        resetToken.setUsed(true);
        pinResetTokenRepository.save(resetToken);

        emailService.sendPinChangedEmail(account.getUser().getEmail(), account.getAccountNumber());
        log.info("Transaction PIN reset via token for account: {}", account.getAccountNumber());
    }

    private User findUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .or(() -> userRepository.findByEmail(username))
                .orElseThrow(() -> new AccountNotFoundException("User not found: " + username));
    }

    private void validatePin(String pin) {
        if (pin == null || !pin.matches("^\\d{4}$")) {
            throw new InvalidTransactionException("Transaction PIN must be exactly 4 digits");
        }
    }

    private UserProfileResponse buildProfileResponse(User user) {
        BigDecimal totalBalance = user.getAccounts().stream()
                .filter(a -> a.getStatus() != AccountStatus.CLOSED)
                .map(Account::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int totalAccounts = (int) user.getAccounts().stream()
                .filter(a -> a.getStatus() != AccountStatus.CLOSED)
                .count();

        return UserProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .dateOfBirth(user.getDateOfBirth())
                .gender(user.getGender())
                .address(user.getAddress())
                .aadhaarNumber(user.getAadhaarNumber())
                .panNumber(user.getPanNumber())
                .createdAt(user.getCreatedAt())
                .totalAccounts(totalAccounts)
                .totalBalance(totalBalance)
                .build();
    }
}
