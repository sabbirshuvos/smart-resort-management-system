package com.srms.web;

import java.time.Year;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.srms.config.AppProperties;

/** Values every template needs (resort name, year for the footer). */
@ControllerAdvice
public class GlobalModelAttributes {

    private final AppProperties appProperties;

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
