package com.srms.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.auth.dto.RegistrationForm;
import com.srms.user.entity.Guest;
import com.srms.user.entity.RoleName;
import com.srms.user.entity.User;
import com.srms.user.repository.GuestRepository;
import com.srms.user.service.UserService;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final UserService userService;
    private final GuestRepository guestRepository;

    public RegistrationService(UserService userService, GuestRepository guestRepository) {
        this.userService = userService;
        this.guestRepository = guestRepository;
    }

    /** Creates the login account and the guest profile in one transaction. The role is always GUEST. */
    @Transactional
    public User registerGuest(RegistrationForm form) {
        User user = userService.createUser(
                form.getFullName(), form.getEmail(), form.getPassword(), RoleName.GUEST, false);
        guestRepository.save(new Guest(user, form.getPhone().trim()));
        log.info("Guest registered: userId={}", user.getId());
        return user;
    }
}
