package com.cwa.techstore.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Application settings, bound from the {@code app.*} namespace.
 * Every value can be overridden with an environment variable, e.g. {@code APP_ADMIN_PASSWORD}.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(@DefaultValue Admin admin, @DefaultValue Login login) {

    /** Initial administrator, created on first start when the user table is empty. */
    public record Admin(
            @DefaultValue("admin") String username,
            @DefaultValue("admin@techstore.local") String email,
            @DefaultValue("Administrator") String fullName,
            String password) {
    }

    /** Brute-force protection for the login form. */
    public record Login(
            @DefaultValue("5") int maxFailedAttempts,
            @DefaultValue("15m") Duration lockDuration) {
    }
}
