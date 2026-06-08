package com.aegisbank.repository;

import com.aegisbank.entity.AccountApplication;
import com.aegisbank.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AccountApplicationRepository extends JpaRepository<AccountApplication, Long> {
    List<AccountApplication> findByUserId(Long userId);
    List<AccountApplication> findByStatus(ApplicationStatus status);
    long countByStatus(ApplicationStatus status);
}
