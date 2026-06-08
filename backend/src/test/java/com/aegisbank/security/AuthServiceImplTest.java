package com.aegisbank.security;

import com.aegisbank.dto.request.LoginRequest;
import com.aegisbank.dto.request.RegisterRequest;
import com.aegisbank.dto.response.UserResponse;
import com.aegisbank.entity.User;
import com.aegisbank.enums.UserRole;
import com.aegisbank.exception.DuplicateResourceException;
import com.aegisbank.mapper.EntityMapper;
import com.aegisbank.repository.PasswordResetTokenRepository;
import com.aegisbank.repository.UserRepository;
import com.aegisbank.service.EmailService;
import com.aegisbank.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private JwtProperties jwtProperties;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private EntityMapper entityMapper;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void register_shouldFailWhenEmailExists() {
        RegisterRequest request = RegisterRequest.builder()
                .username("test")
                .fullName("Test User")
                .email("test@test.com")
                .phone("+1234567890")
                .password("Test@1234")
                .confirmPassword("Test@1234")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .gender("MALE")
                .build();

        when(userRepository.existsByEmail("test@test.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> authService.register(request));
    }

    @Test
    void login_shouldFailWithInvalidCredentials() {
        LoginRequest request = LoginRequest.builder()
                .username("test@test.com")
                .password("wrong")
                .build();

        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class,
                () -> authService.login(request));
    }

    @Test
    void login_shouldSucceedWithValidCredentials() {
        LoginRequest request = LoginRequest.builder()
                .username("test@test.com")
                .password("Test@1234")
                .build();

        User user = User.builder()
                .id(1L)
                .username("test")
                .email("test@test.com")
                .phone("+1234567890")
                .password("encodedPassword")
                .role(UserRole.USER)
                .enabled(true)
                .build();

        UserResponse userResponse = UserResponse.builder()
                .id(1L)
                .username("test")
                .email("test@test.com")
                .fullName("Test User")
                .phone("+1234567890")
                .role(UserRole.USER)
                .enabled(true)
                .build();

        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken("test@test.com", "Test@1234"));

        when(userRepository.findByUsername("test@test.com")).thenReturn(Optional.of(user));

        when(jwtTokenProvider.generateToken(any())).thenReturn("jwt-token");

        when(jwtProperties.getExpirationMs()).thenReturn(86400000L);

        when(entityMapper.toUserResponse(user)).thenReturn(userResponse);

        var response = authService.login(request);

        assertNotNull(response);
        assertEquals("jwt-token", response.getToken());
    }
}