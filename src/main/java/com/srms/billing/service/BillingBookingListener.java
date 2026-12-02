package com.srms.billing.service;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.srms.booking.event.BookingEvent;

/** Keeps invoices in step with bookings: confirmed bookings get an invoice, cancelled ones lose it. */
@Component
public class BillingBookingListener {

    private final InvoiceService invoiceService;

    public BillingBookingListener(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @EventListener
    public void on(BookingEvent event) {
        switch (event.type()) {
            case CONFIRMED -> invoiceService.createForBooking(event.bookingId());
            case CANCELLED -> invoiceService.voidForBooking(event.bookingId());
            default -> {
                // other events do not affect billing
            }
        }
    }
}
