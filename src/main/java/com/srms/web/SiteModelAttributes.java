package com.srms.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.srms.config.SiteProperties;

/** Makes the public site details (contact info, currency symbol) available to every template as "site". */
@ControllerAdvice
public class SiteModelAttributes {

    private final SiteProperties siteProperties;

    public SiteModelAttributes(SiteProperties siteProperties) {
        this.siteProperties = siteProperties;
    }

    @ModelAttribute("site")
    public SiteProperties site() {
        return siteProperties;
    }
}
