package com.srms.common.sequence;

import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates unique codes. The sequence row is locked while a number is taken, so two requests
 * can never receive the same code. Rows for the standard names are seeded by migration V4 and
 * are created on demand if missing (for example in tests).
 */
@Service
public class CodeGenerator {

    public static final String BOOKING = "BOOKING";
    public static final String INVOICE = "INVOICE";
    public static final String EMPLOYEE = "EMPLOYEE";
    public static final String COMPLAINT = "COMPLAINT";
    public static final String SERVICE_REQUEST = "SERVICE_REQUEST";

    private final CodeSequenceRepository repository;

    public CodeGenerator(CodeSequenceRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public long nextNumber(String name) {
        CodeSequence sequence = repository.findForUpdate(name)
                .orElseGet(() -> repository.saveAndFlush(new CodeSequence(name)));
        return sequence.take();
    }

    public String bookingReference() {
        return "BK-" + LocalDate.now().getYear() + "-" + String.format("%05d", nextNumber(BOOKING));
    }

    public String invoiceNumber() {
        return "INV-" + LocalDate.now().getYear() + "-" + String.format("%06d", nextNumber(INVOICE));
    }

    public String employeeCode() {
        return "EMP-" + String.format("%04d", nextNumber(EMPLOYEE));
    }

    public String complaintReference() {
        return "CMP-" + String.format("%05d", nextNumber(COMPLAINT));
    }

    public String serviceRequestReference() {
        return "SRQ-" + String.format("%05d", nextNumber(SERVICE_REQUEST));
    }
}
