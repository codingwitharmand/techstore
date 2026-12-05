package com.cwa.techstore.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserEditForm implements PasswordFields {

    @NotBlank(message = "Enter the full name")
    @Size(max = 100, message = "Full name must be at most 100 characters")
    private String fullName;

    @NotBlank(message = "Enter an email address")
    @Email(message = "Enter a valid email address")
    @Size(max = 255, message = "Email must be at most 255 characters")
    private String email;

    @NotNull(message = "Choose a role")
    private Role role;

    private boolean enabled;

    /** Optional: left empty, the password does not change. */
    private String newPassword;

    private String confirmPassword;

    public static UserEditForm from(AppUser user) {
        UserEditForm form = new UserEditForm();
        form.setFullName(user.getFullName());
        form.setEmail(user.getEmail());
        form.setRole(user.getRole());
        form.setEnabled(user.isEnabled());
        return form;
    }
}
