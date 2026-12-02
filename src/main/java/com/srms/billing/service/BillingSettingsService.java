package com.srms.billing.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.srms.billing.dto.BillingSettingsForm;
import com.srms.billing.entity.BillingSettings;
import com.srms.billing.repository.BillingSettingsRepository;
import com.srms.config.AppProperties;
import com.srms.notification.service.AuditService;

/** Current tax and service-charge percentages. The first read creates the row from application.yml if it is missing. */
@Service
public class BillingSettingsService {

    private final BillingSettingsRepository repository;
    private final AppProperties properties;
    private final AuditService audit;

    public BillingSettingsService(BillingSettingsRepository repository, AppProperties properties, AuditService audit) {
        this.repository = repository;
        this.properties = properties;
        this.audit = audit;
    }

    @Transactional
    public BillingSettings get() {
        return repository.findFirstByOrderByIdAsc().orElseGet(() -> repository.save(new BillingSettings(
                properties.billing().taxPercent(), properties.billing().serviceChargePercent())));
    }

    @Transactional
    public void update(BillingSettingsForm form) {
        BillingSettings settings = get();
        settings.update(form.getTaxPercent(), form.getServiceChargePercent());
        audit.log("BILLING_SETTINGS_UPDATED", "BillingSettings", settings.getId(),
                "tax=" + form.getTaxPercent() + "%, service=" + form.getServiceChargePercent() + "%");
    }
}
