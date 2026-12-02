package com.srms.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.srms.user.entity.Guest;

public interface GuestRepository extends JpaRepository<Guest, Long> {

    Optional<Guest> findByUser_Id(Long userId);
}
