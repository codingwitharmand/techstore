package com.cwa.techstore.common;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Messages shown once, after a redirect, by the layout. */
public final class Flash {

    private Flash() {
    }

    public static void success(RedirectAttributes attributes, String message) {
        attributes.addFlashAttribute("flashSuccess", message);
    }

    public static void error(RedirectAttributes attributes, String message) {
        attributes.addFlashAttribute("flashError", message);
    }
}
