package com.srms.room.controller;

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.srms.billing.BillingCalculator;
import com.srms.billing.service.InvoiceService;
import com.srms.room.dto.RoomSearchCriteria;

/** Uses the booking form's pricing rules. A hypothetical rate is never a booking or a quote. */
@RestController
public class StayEstimateController {
    private final InvoiceService invoices;

    public StayEstimateController(InvoiceService invoices) {
        this.invoices = invoices;
    }

    @GetMapping("/rooms/estimate")
    public ResponseEntity<BillingCalculator.Totals> estimate(@RequestParam String rate, @RequestParam int nights) {
        if (nights < 1 || nights > RoomSearchCriteria.MAX_NIGHTS
                || !rate.matches("[0-9]{1,7}(\\.[0-9]{1,2})?")) {
            return ResponseEntity.badRequest().build();
        }
        BigDecimal price = new BigDecimal(rate);
        if (price.signum() == 0) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(invoices.estimate(price.multiply(BigDecimal.valueOf(nights))));
    }
}
