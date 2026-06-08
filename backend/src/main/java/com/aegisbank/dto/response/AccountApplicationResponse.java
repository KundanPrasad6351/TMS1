package com.aegisbank.dto.response;

import com.aegisbank.enums.AccountType;
import com.aegisbank.enums.ApplicationStatus;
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
public class AccountApplicationResponse {
    private Long id;
    private Long userId;
    private String username;
    private String fullName;
    private String address;
    private String aadhaarNumber;
    private String panNumber;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private String gender;
    private AccountType accountType;
    private ApplicationStatus status;
    private Long reviewedBy;
    private LocalDateTime reviewedAt;
    private String remarks;
    private LocalDateTime createdAt;
}
