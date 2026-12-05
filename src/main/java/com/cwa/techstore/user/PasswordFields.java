package com.cwa.techstore.user;

import org.springframework.validation.Errors;

/** A form that sets a password and asks for it twice. */
public interface PasswordFields {

    int MIN_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes. */
    int MAX_LENGTH = 72;

    String getNewPassword();

    String getConfirmPassword();

    default String newPasswordField() {
        return "newPassword";
    }

    /** Checks length and confirmation, when a password was entered. */
    default void validatePassword(Errors errors) {
        String password = getNewPassword();
        if (password == null || password.isEmpty()) {
            return;
        }
        if (password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            errors.rejectValue(newPasswordField(), "password.length",
                    "Password must be " + MIN_LENGTH + " to " + MAX_LENGTH + " characters");
        } else if (password.isBlank()) {
            errors.rejectValue(newPasswordField(), "password.blank", "Password can not be only spaces");
        }
        if (!password.equals(getConfirmPassword())) {
            errors.rejectValue("confirmPassword", "password.mismatch", "Passwords do not match");
        }
    }
}
