package com.cwa.techstore.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/** Counts failed logins (to lock accounts under brute force) and records the last successful login. */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginAttemptListener {

    private final UserService userService;

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        userService.recordSuccessfulLogin(event.getAuthentication().getName());
    }

    @EventListener
    public void onBadCredentials(AuthenticationFailureBadCredentialsEvent event) {
        log.info("Failed login for '{}'", event.getAuthentication().getName());
        userService.recordFailedLogin(event.getAuthentication().getName());
    }
}
