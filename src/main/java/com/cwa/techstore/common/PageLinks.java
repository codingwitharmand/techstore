package com.cwa.techstore.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.util.UriComponentsBuilder;

/** Builds the current URL without its {@code page} parameter, so pagination keeps filters and sorting. */
public final class PageLinks {

    private PageLinks() {
    }

    public static String baseUrl(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return UriComponentsBuilder.fromPath(path)
                .query(request.getQueryString())
                .replaceQueryParam("page")
                .build(true)
                .toUriString();
    }
}
