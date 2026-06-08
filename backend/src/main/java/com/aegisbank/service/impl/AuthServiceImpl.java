package com.aegisbank.service.impl;

import com.aegisbank.dto.request.LoginRequest;
import com.aegisbank.dto.request.RegisterRequest;
import com.aegisbank.dto.response.AuthResponse;
import com.aegisbank.dto.response.UserResponse;
import com.aegisbank.entity.PasswordResetToken;
import com.aegisbank.entity.User;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.DuplicateResourceException;
import com.aegisbank.exception.InvalidTransactionException;
import com.aegisbank.mapper.EntityMapper;
import com.aegisbank.repository.PasswordResetTokenRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.security.JwtProperties;
import com.aegisbank.security.JwtTokenProvider;
import com.aegisbank.service.AuthService;
import com.aegisbank.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final AuthenticationManager authenticationManager;
    private final EntityMapper entityMapper;
    private final EmailService emailService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new InvalidTransactionException("Passwords do not match");
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("Username already registered");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered");
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new DuplicateResourceException("Phone number already registered");
        }

        User user = User.builder()
                .username(request.getUsername())
                .fullName(request.getFullName())
                .dateOfBirth(request.getDateOfBirth())
                .gender(request.getGender())
                .email(request.getEmail())
                .phone(request.getPhone())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(UserRole.USER)
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        log.info("New user registered with username: {}", saved.getUsername());

        // Note: Default account creation upon registration is removed.
        // The user must manually apply for accounts through the account opening workflow.

        return buildAuthResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for username/email: {}", request.getUsername());
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        User user = userRepository.findByUsername(authentication.getName())
                .or(() -> userRepository.findByEmail(authentication.getName()))
                .orElseThrow(() -> new DuplicateResourceException("User not found"));

        log.info("Successful login for username: {}", user.getUsername());
        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean verifyIdentity(String email, String phone) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidTransactionException("Identity verification failed: email not found"));
        if (!user.getPhone().equals(phone.trim())) {
            throw new InvalidTransactionException("Identity verification failed: phone number does not match");
        }
        return true;
    }

    @Override
    @Transactional
    public String sendResetEmail(String email, String phone) {
        // Step 1: Verify Identity
        verifyIdentity(email, phone);
        User user = userRepository.findByEmail(email).get();

        // Step 2: Generate Reset Token
        String token = UUID.randomUUID().toString();
        
        // Invalidate old unused tokens first
        passwordResetTokenRepository.findByUserIdAndUsedFalse(user.getId())
                .ifPresent(t -> {
                    t.setUsed(true);
                    passwordResetTokenRepository.save(t);
                });

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .token(token)
                .expiryTime(LocalDateTime.now().plusMinutes(15))
                .used(false)
                .build();
        passwordResetTokenRepository.save(resetToken);

        // Step 3: Send Simulated Email
        emailService.sendPasswordResetEmail(user.getEmail(), token);
        return "Reset email sent successfully";
    }

    @Override
    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidTransactionException("Invalid or expired password reset token"));

        if (resetToken.isUsed()) {
            throw new InvalidTransactionException("Token has already been used");
        }
        if (resetToken.getExpiryTime().isBefore(LocalDateTime.now())) {
            throw new InvalidTransactionException("Token has expired");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);

        emailService.sendPasswordChangedEmail(user.getEmail());
        log.info("Password successfully reset via token for user: {}", user.getUsername());
    }

    private AuthResponse buildAuthResponse(User user) {
        var userDetails = org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities("ROLE_" + user.getRole().name())
                .build();

        String token = jwtTokenProvider.generateToken(userDetails);
        UserResponse userResponse = entityMapper.toUserResponse(user);

        return AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresIn(jwtProperties.getExpirationMs())
                .user(userResponse)
                .build();
    }
}
