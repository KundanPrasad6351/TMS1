package com.aegisbank.dto.response;

import com.aegisbank.enums.UserRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String phone;
    private UserRole role;
    private boolean enabled;
    private LocalDate dateOfBirth;
    private String gender;
    private String address;
    private String aadhaarNumber;
    private String panNumber;
    private LocalDateTime createdAt;
}
