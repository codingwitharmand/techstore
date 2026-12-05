package com.cwa.techstore.user;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class UserCreateForm implements PasswordFields {

    @NotBlank(message = "Enter a username")
    @Size(min = 3, max = 50, message = "Username must be 3 to 50 characters")
    @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Use only letters, digits, dots, dashes and underscores")
    private String username;

    @NotBlank(message = "Enter the full name")
    @Size(max = 100, message = "Full name must be at most 100 characters")
    private String fullName;

    @NotBlank(message = "Enter an email address")
    @Email(message = "Enter a valid email address")
    @Size(max = 255, message = "Email must be at most 255 characters")
    private String email;

    @NotNull(message = "Choose a role")
    private Role role = Role.VIEWER;

    private boolean enabled = true;

    @NotBlank(message = "Enter a password")
    private String password;

    @NotBlank(message = "Confirm the password")
    private String confirmPassword;

    @Override
    public String getNewPassword() {
        return password;
    }

    @Override
    public String newPasswordField() {
        return "password";
    }
}
