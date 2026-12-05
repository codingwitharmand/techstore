package com.cwa.techstore.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PasswordChangeForm implements PasswordFields {

    @NotBlank(message = "Enter your current password")
    private String currentPassword;

    @NotBlank(message = "Enter a new password")
    private String newPassword;

    @NotBlank(message = "Confirm the new password")
    private String confirmPassword;
}
