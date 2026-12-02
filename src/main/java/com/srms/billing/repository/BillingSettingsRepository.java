package com.srms.billing.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.srms.billing.entity.BillingSettings;

public interface BillingSettingsRepository extends JpaRepository<BillingSettings, Long> {

    Optional<BillingSettings> findFirstByOrderByIdAsc();
}
