package com.aegisbank.repository;

import com.aegisbank.entity.PinResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PinResetTokenRepository extends JpaRepository<PinResetToken, Long> {
    Optional<PinResetToken> findByToken(String token);
    Optional<PinResetToken> findByAccountIdAndUsedFalse(Long accountId);
}
