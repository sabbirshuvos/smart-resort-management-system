package com.srms.common.web;

import java.net.URI;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.srms.common.exception.BusinessRuleException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Turns a broken business rule into a friendly message. The visitor is sent back to the page they
 * came from (only the path of a same-host Referer is used, so this cannot become an open redirect).
 */
@ControllerAdvice
public class BusinessRuleAdvice {

    @ExceptionHandler(BusinessRuleException.class)
    public String handle(BusinessRuleException exception, HttpServletRequest request, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        return "redirect:" + backPath(request);
    }

    static String backPath(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null) {
            try {
                URI uri = URI.create(referer);
                String path = uri.getRawPath();
                boolean sameHost = uri.getHost() != null && uri.getHost().equalsIgnoreCase(request.getServerName());
                if (sameHost && path != null && path.startsWith("/") && !path.startsWith("//")
                        && !path.equals(request.getRequestURI())) {
                    return uri.getRawQuery() == null ? path : path + "?" + uri.getRawQuery();
                }
            } catch (IllegalArgumentException ignored) {
                // fall through to the default
            }
        }
        return "/dashboard";
    }
}
