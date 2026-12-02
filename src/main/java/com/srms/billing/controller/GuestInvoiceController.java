package com.srms.billing.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.auth.security.AppUserDetails;
import com.srms.billing.dto.InvoiceRow;
import com.srms.billing.dto.PaymentForm;
import com.srms.billing.entity.PaymentMethod;
import com.srms.billing.service.InvoiceService;
import com.srms.common.web.Forms;
import com.srms.common.web.PageNav;

import jakarta.validation.Valid;

/** A guest's own invoices. Other guests' invoices answer 404. */
@Controller
public class GuestInvoiceController {

    private final InvoiceService invoiceService;

    public GuestInvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/guest/invoices")
    public String list(@AuthenticationPrincipal AppUserDetails user, @RequestParam(defaultValue = "0") int page, Model model) {
        Page<InvoiceRow> invoices = invoiceService.listForGuest(user.getId(), page);
        model.addAttribute("invoices", invoices);
        model.addAttribute("outstanding", invoiceService.outstandingForGuest(user.getId()));
        model.addAttribute("pageNav", PageNav.of(invoices, p -> "/guest/invoices?page=" + p));
        return "guest/invoices/list";
    }

    @GetMapping("/guest/invoices/{id}")
    public String details(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id, Model model) {
        model.addAttribute("invoice", invoiceService.getForGuest(user.getId(), id));
        model.addAttribute("paymentForm", new PaymentForm());
        model.addAttribute("methods", java.util.Arrays.stream(PaymentMethod.values())
                .filter(m -> m != PaymentMethod.CASH).toList());
        return "guest/invoices/detail";
    }

    @PostMapping("/guest/invoices/{id}/pay")
    public String pay(@AuthenticationPrincipal AppUserDetails user, @PathVariable Long id,
                      @Valid @ModelAttribute("paymentForm") PaymentForm form, BindingResult binding, RedirectAttributes redirect) {
        String error = Forms.firstError(binding);
        if (error != null) {
            redirect.addFlashAttribute("errorMessage", error);
        } else {
            invoiceService.payAsGuest(user.getId(), id, form);
            redirect.addFlashAttribute("successMessage", "Payment recorded (demo). Thank you!");
        }
        return "redirect:/guest/invoices/" + id;
    }
}
