package com.aegisbank.dto.request;

import lombok.Data;

@Data
public class LogAccessRequest {
    private String accountNumber;
    private String username;
}
