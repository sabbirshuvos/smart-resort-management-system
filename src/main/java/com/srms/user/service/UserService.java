package com.srms.user.service;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.common.exception.BusinessRuleException;
import com.srms.common.exception.ResourceNotFoundException;
import com.srms.user.entity.Role;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;
import com.srms.user.repository.RoleRepository;
import com.srms.user.repository.UserRepository;

/** Account rules shared by registration, the admin seed and (later) staff management. */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** Emails are stored trimmed and in lower case. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public User createUser(String fullName, String email, String rawPassword, RoleName roleName,
                           boolean passwordChangeRequired) {
        String normalizedEmail = normalizeEmail(email);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException("An account with this email already exists.");
        }
        Role role = roleRepository.findByName(roleName.name())
                .orElseThrow(() -> new IllegalStateException(
                        "Role " + roleName + " is missing. Check that Flyway migration V2 has run."));

        User user = new User(normalizedEmail, passwordEncoder.encode(rawPassword), fullName.trim(), role);
        user.setPasswordChangeRequired(passwordChangeRequired);
        return userRepository.save(user);
    }

    /** Admin sets a temporary password. The policy is checked and the user must change it at next login. */
    @Transactional
    public void resetPassword(Long userId, String temporaryPassword) {
        if (!com.srms.auth.validation.PasswordRules.isStrong(temporaryPassword)) {
            throw new BusinessRuleException(com.srms.auth.validation.PasswordRules.MESSAGE);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.adminResetPassword(passwordEncoder.encode(temporaryPassword));
    }

    @Transactional(readOnly = true)
    public boolean adminExists() {
        return userRepository.existsByRole_Name(RoleName.ADMIN.name());
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("Your current password is incorrect.");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("Choose a new password that is different from the current one.");
        }
        user.changePassword(passwordEncoder.encode(newPassword));
    }
}
