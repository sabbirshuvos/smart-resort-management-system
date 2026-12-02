package com.srms.auth.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.user.repository.UserRepository;

/** Loads accounts by email for Spring Security. */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return loadAppUser(username);
    }

    @Transactional(readOnly = true)
    public AppUserDetails loadAppUser(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim())
                .map(AppUserDetails::from)
                .orElseThrow(() -> new UsernameNotFoundException("No account for this email."));
    }
}
