package com.srms.auth.security;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;

/** The signed-in user as Spring Security sees it. Stored in the session, so it holds no entities. */
public class AppUserDetails implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final Long id;
    private final String email;
    private final String fullName;
    private final RoleName roleName;
    private final boolean enabled;
    private final boolean passwordChangeRequired;
    private final LocalDateTime lockedUntil;
    private String passwordHash;

    public AppUserDetails(Long id, String email, String passwordHash, String fullName, RoleName roleName,
                          boolean enabled, boolean passwordChangeRequired, LocalDateTime lockedUntil) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.roleName = roleName;
        this.enabled = enabled;
        this.passwordChangeRequired = passwordChangeRequired;
        this.lockedUntil = lockedUntil;
    }

    public static AppUserDetails from(User user) {
        return new AppUserDetails(
                user.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getFullName(),
                user.getRole().getRoleName(),
                user.isEnabled(),
                user.isPasswordChangeRequired(),
                user.getLockedUntil());
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public RoleName getRoleName() {
        return roleName;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(roleName.getAuthority()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return lockedUntil == null || !lockedUntil.isAfter(LocalDateTime.now());
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    /** Called by Spring Security after login so the password hash does not stay in the session. */
    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AppUserDetails that && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(email);
    }
}
