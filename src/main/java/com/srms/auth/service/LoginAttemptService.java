package com.srms.auth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.config.SecurityProperties;
import com.srms.user.entity.User;
import com.srms.user.repository.UserRepository;

/** Tracks failed logins and applies the temporary account lock. */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    private final UserRepository userRepository;
    private final SecurityProperties securityProperties;
    private final Clock clock;

    public LoginAttemptService(UserRepository userRepository, SecurityProperties securityProperties, Clock clock) {
        this.userRepository = userRepository;
        this.securityProperties = securityProperties;
        this.clock = clock;
    }

    /** @return true if this failure locked the account */
    @Transactional
    public boolean recordFailure(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        Optional<User> found = userRepository.findByEmailIgnoreCase(email.trim());
        if (found.isEmpty()) {
            return false;
        }
        User user = found.get();
        boolean locked = user.recordFailedLogin(
                LocalDateTime.now(clock),
                securityProperties.maxFailedAttempts(),
                Duration.ofMinutes(securityProperties.lockMinutes()));
        if (locked) {
            log.warn("Account locked after repeated failed logins: userId={}", user.getId());
        }
        return locked;
    }

    @Transactional
    public void recordSuccess(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        userRepository.findByEmailIgnoreCase(email.trim())
                .ifPresent(user -> user.recordSuccessfulLogin(LocalDateTime.now(clock)));
    }
}
