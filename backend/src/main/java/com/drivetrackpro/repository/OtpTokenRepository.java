package com.drivetrackpro.repository;

import com.drivetrackpro.entity.OtpToken;
import com.drivetrackpro.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {
    Optional<OtpToken> findTopByUserAndUsedFalseOrderByGeneratedAtDesc(User user);
    List<OtpToken> findAllByOrderByGeneratedAtDesc();
    List<OtpToken> findTop50ByOrderByGeneratedAtDesc();
}
