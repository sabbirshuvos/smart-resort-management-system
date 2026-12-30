package com.srms.web;

import java.time.Year;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.srms.config.AppProperties;

/** Values every template needs (resort name, year for the footer). */
@ControllerAdvice
public class GlobalModelAttributes {

    private final AppProperties appProperties;

    @Value("${srms.showcase.enabled:false}")
    private boolean bookingDemo;

    @ModelAttribute("bookingDemo")
    public boolean bookingDemo() {
        return bookingDemo;
    }

    public GlobalModelAttributes(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @ModelAttribute("resortName")
    public String resortName() {
        return appProperties.resortName();
    }

    @ModelAttribute("currentYear")
    public int currentYear() {
        return Year.now().getValue();
    }
}
