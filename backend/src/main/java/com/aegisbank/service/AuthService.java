package com.aegisbank.service;

import com.aegisbank.dto.request.LoginRequest;
import com.aegisbank.dto.request.RegisterRequest;
import com.aegisbank.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    boolean verifyIdentity(String email, String phone);
    String sendResetEmail(String email, String phone);
    void resetPassword(String token, String newPassword);
}
