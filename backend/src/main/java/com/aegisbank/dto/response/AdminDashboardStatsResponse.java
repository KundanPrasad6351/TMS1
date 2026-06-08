package com.aegisbank.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardStatsResponse {
    private long totalRegisteredUsers;
    private long totalActiveAccounts;
    private long totalFrozenAccounts;
    private long totalPendingApplications;
}
