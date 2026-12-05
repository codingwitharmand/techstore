package com.cwa.techstore.user;

import com.cwa.techstore.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Creates an administrator on first start, when there is no user at all.
 * The password comes from {@code APP_ADMIN_PASSWORD}; without it, a random one is generated and logged once.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InitialAdminCreator implements ApplicationRunner {

    private final UserService userService;
    private final AppProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        if (userService.count() > 0) {
            return;
        }
        AppProperties.Admin admin = properties.admin();
        String password = admin.password();
        boolean generated = !StringUtils.hasText(password);
        if (generated) {
            password = generatePassword();
        }
        AppUser user = userService.createInitialAdmin(admin.username(), admin.email(), admin.fullName(), password);
        if (generated) {
            log.warn("""

                    ==============================================================
                     No users found: created administrator '{}'
                     Generated password: {}
                     Sign in and change it from your profile page.
                     Set APP_ADMIN_PASSWORD to choose it instead.
                    ==============================================================""", user.getUsername(), password);
        } else {
            log.info("No users found: created administrator '{}' from configuration", user.getUsername());
        }
    }

    private static String generatePassword() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
