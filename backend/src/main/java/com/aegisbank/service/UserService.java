package com.aegisbank.service;

import com.aegisbank.dto.request.ChangePasswordRequest;
import com.aegisbank.dto.request.UserProfileRequest;
import com.aegisbank.dto.response.UserProfileResponse;

public interface UserService {
    UserProfileResponse getUserProfile(String username);
    UserProfileResponse getUserProfileById(Long userId);
    UserProfileResponse updateUserProfile(UserProfileRequest request, String username);
    UserProfileResponse adminUpdateUserProfile(Long userId, UserProfileRequest request, String adminUsername);
    void changePassword(ChangePasswordRequest request, String username);
    void changeTransactionPin(String accountNumber, String oldPin, String newPin, String username);
    String forgotTransactionPin(String email, String phone, String accountNumber);
    void resetTransactionPin(String token, String newPin);
}
