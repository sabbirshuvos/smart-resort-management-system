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
import org.springframework.web.util.UriComponentsBuilder;

import com.srms.auth.security.AppUserDetails;
import com.srms.billing.dto.BillingSettingsForm;
import com.srms.billing.dto.ChargeForm;
import com.srms.billing.dto.DiscountForm;
import com.srms.billing.dto.InvoiceRow;
import com.srms.billing.dto.PaymentForm;
import com.srms.billing.entity.BillingSettings;
import com.srms.billing.entity.InvoiceStatus;
import com.srms.billing.entity.PaymentMethod;
import com.srms.billing.service.BillingSettingsService;
import com.srms.billing.service.InvoiceService;
import com.srms.common.web.Forms;
import com.srms.common.web.PageNav;

import jakarta.validation.Valid;

/** Admin billing: invoice list, payments, discounts, extra charges and tax settings. */
@Controller
public class AdminBillingController {

    private final InvoiceService invoiceService;
    private final BillingSettingsService settingsService;

    public AdminBillingController(InvoiceService invoiceService, BillingSettingsService settingsService) {
        this.invoiceService = invoiceService;
        this.settingsService = settingsService;
    }

    @GetMapping("/admin/billing")
    public String list(@RequestParam(required = false) InvoiceStatus status, @RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        Page<InvoiceRow> invoices = invoiceService.search(status, q, page);
        model.addAttribute("invoices", invoices);
        model.addAttribute("statuses", InvoiceStatus.values());
        model.addAttribute("status", status);
        model.addAttribute("q", q);
        model.addAttribute("pageNav", PageNav.of(invoices, p -> {
            UriComponentsBuilder b = UriComponentsBuilder.fromPath("/admin/billing").queryParam("page", p);
            if (status != null) {
                b.queryParam("status", status);
            }
            if (q != null && !q.isBlank()) {
                b.queryParam("q", q);
            }
            return b.build().encode().toUriString();
        }));
        return "admin/billing/list";
    }

    @GetMapping("/admin/billing/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("invoice", invoiceService.get(id));
        model.addAttribute("paymentForm", new PaymentForm());
        model.addAttribute("discountForm", new DiscountForm());
        model.addAttribute("chargeForm", new ChargeForm());
        model.addAttribute("methods", PaymentMethod.values());
        return "admin/billing/detail";
    }

    @PostMapping("/admin/billing/{id}/payments")
    public String pay(@PathVariable Long id, @Valid @ModelAttribute("paymentForm") PaymentForm form, BindingResult binding,
                      @AuthenticationPrincipal AppUserDetails user, RedirectAttributes redirect) {
        String error = Forms.firstError(binding);
        if (error != null) {
            redirect.addFlashAttribute("errorMessage", error);
        } else {
            invoiceService.recordPayment(id, form, user.getId());
            redirect.addFlashAttribute("successMessage", "Payment recorded.");
        }
        return "redirect:/admin/billing/" + id;
    }

    @PostMapping("/admin/billing/{id}/discount")
    public String discount(@PathVariable Long id, @Valid @ModelAttribute("discountForm") DiscountForm form,
                           BindingResult binding, RedirectAttributes redirect) {
        String error = Forms.firstError(binding);
        if (error != null) {
            redirect.addFlashAttribute("errorMessage", error);
        } else {
            invoiceService.applyDiscount(id, form);
            redirect.addFlashAttribute("successMessage", "Discount saved.");
        }
        return "redirect:/admin/billing/" + id;
    }

    @PostMapping("/admin/billing/{id}/charges")
    public String charge(@PathVariable Long id, @Valid @ModelAttribute("chargeForm") ChargeForm form,
                         BindingResult binding, RedirectAttributes redirect) {
        String error = Forms.firstError(binding);
        if (error != null) {
            redirect.addFlashAttribute("errorMessage", error);
        } else {
            invoiceService.addCharge(id, form);
            redirect.addFlashAttribute("successMessage", "Charge added.");
        }
        return "redirect:/admin/billing/" + id;
    }

    @GetMapping("/admin/billing/settings")
    public String settings(Model model) {
        BillingSettings current = settingsService.get();
        BillingSettingsForm form = new BillingSettingsForm();
        form.setTaxPercent(current.getTaxPercent());
        form.setServiceChargePercent(current.getServiceChargePercent());
        model.addAttribute("form", form);
        return "admin/billing/settings";
    }

    @PostMapping("/admin/billing/settings")
    public String saveSettings(@Valid @ModelAttribute("form") BillingSettingsForm form, BindingResult binding,
                               RedirectAttributes redirect) {
        if (binding.hasErrors()) {
            return "admin/billing/settings";
        }
        settingsService.update(form);
        redirect.addFlashAttribute("successMessage", "Billing settings saved. They apply to new invoices only.");
        return "redirect:/admin/billing/settings";
    }
}
