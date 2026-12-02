package com.srms.common.web;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import org.springframework.data.domain.Page;

/** Pagination links for a template. Page numbers shown to people start at 1. */
public record PageNav(List<PageLink> links, String prevUrl, String nextUrl, int totalPages) {

    public record PageLink(int label, String url, boolean current) {
    }

    public static PageNav of(Page<?> page, IntFunction<String> urlForPage) {
        int current = page.getNumber();
        int total = page.getTotalPages();
        int start = Math.max(0, current - 3);
        int end = Math.min(total - 1, start + 6);
        start = Math.max(0, end - 6);

        List<PageLink> links = new ArrayList<>();
        for (int i = start; i <= end; i++) {
            links.add(new PageLink(i + 1, urlForPage.apply(i), i == current));
        }
        return new PageNav(links,
                page.hasPrevious() ? urlForPage.apply(current - 1) : null,
                page.hasNext() ? urlForPage.apply(current + 1) : null,
                total);
    }
}
