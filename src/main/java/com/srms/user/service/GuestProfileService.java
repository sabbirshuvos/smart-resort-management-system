package com.srms.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.common.exception.ResourceNotFoundException;
import com.srms.user.entity.Guest;
import com.srms.user.repository.GuestRepository;

/** A guest's own contact details. */
@Service
public class GuestProfileService {

    public record GuestProfile(String fullName, String email, String phone, String address, String nationality) {
    }

    private final GuestRepository guests;

    public GuestProfileService(GuestRepository guests) {
        this.guests = guests;
    }

    @Transactional(readOnly = true)
    public GuestProfile get(Long userId) {
        Guest g = load(userId);
        return new GuestProfile(g.getUser().getFullName(), g.getUser().getEmail(), g.getPhone(), g.getAddress(), g.getNationality());
    }

    @Transactional
    public void update(Long userId, String phone, String address, String nationality) {
        Guest g = load(userId);
        g.setPhone(phone.trim());
        g.setAddress(address == null || address.isBlank() ? null : address.trim());
        g.setNationality(nationality == null || nationality.isBlank() ? null : nationality.trim());
    }

    private Guest load(Long userId) {
        return guests.findByUser_Id(userId).orElseThrow(() -> new ResourceNotFoundException("Guest profile not found."));
    }
}
