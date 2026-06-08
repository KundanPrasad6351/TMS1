package com.aegisbank.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileRequest {

    @Size(max = 50, message = "Username must not exceed 50 characters")
    private String username;

    @Size(max = 150, message = "Full name must not exceed 150 characters")
    private String fullName;

    private LocalDate dateOfBirth;

    private String gender;

    @Email(message = "Invalid email format")
    @Size(max = 255)
    private String email;

    @Pattern(regexp = "^\\+?[0-9\\-\\s]{7,15}$", message = "Please enter a valid phone number")
    private String phone;

    private String address;

    @Pattern(regexp = "^\\d{12}$", message = "Aadhaar number must be exactly 12 digits")
    private String aadhaarNumber;

    @Pattern(regexp = "^[A-Z]{5}\\d{4}[A-Z]$", message = "PAN must be a valid 10-character alphanumeric code")
    private String panNumber;
}
