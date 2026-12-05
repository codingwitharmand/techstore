package com.cwa.techstore.web;

import com.cwa.techstore.user.AppUser;
import com.cwa.techstore.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Exposes the signed-in account as {@code currentUser} to every view, for the navigation bar. */
@Slf4j
@ControllerAdvice
@RequiredArgsConstructor
public class CurrentUserAdvice {

    private final UserService userService;

    @ModelAttribute("currentUser")
    public AppUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        try {
            return userService.findByLogin(authentication.getName()).orElse(null);
        } catch (RuntimeException e) {
            // Never let the navigation bar break a page (an error page in particular).
            log.warn("Could not load the current user: {}", e.getMessage());
            return null;
        }
    }
}
