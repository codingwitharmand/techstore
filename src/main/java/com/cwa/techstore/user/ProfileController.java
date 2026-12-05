package com.cwa.techstore.user;

import com.cwa.techstore.common.FieldConflictException;
import com.cwa.techstore.common.Flash;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping
    public String show(@AuthenticationPrincipal UserDetails principal, Model model) {
        AppUser user = userService.getByUsername(principal.getUsername());
        return page(model, user, ProfileForm.from(user), new PasswordChangeForm());
    }

    @PostMapping
    public String updateProfile(@AuthenticationPrincipal UserDetails principal,
                                @Valid @ModelAttribute("profile") ProfileForm form, BindingResult result,
                                Model model, RedirectAttributes redirect) {
        AppUser user = userService.getByUsername(principal.getUsername());
        if (!result.hasErrors()) {
            try {
                userService.updateProfile(principal.getUsername(), form);
                Flash.success(redirect, "Your profile was updated.");
                return "redirect:/profile";
            } catch (FieldConflictException e) {
                result.rejectValue(e.getField(), "conflict", e.getMessage());
            }
        }
        return page(model, user, form, new PasswordChangeForm());
    }

    @PostMapping("/password")
    public String changePassword(@AuthenticationPrincipal UserDetails principal,
                                 @Valid @ModelAttribute("passwordForm") PasswordChangeForm form, BindingResult result,
                                 Model model, RedirectAttributes redirect) {
        AppUser user = userService.getByUsername(principal.getUsername());
        form.validatePassword(result);
        if (!result.hasErrors()) {
            try {
                userService.changePassword(principal.getUsername(), form);
                Flash.success(redirect, "Your password was changed.");
                return "redirect:/profile";
            } catch (FieldConflictException e) {
                result.rejectValue(e.getField(), "conflict", e.getMessage());
            }
        }
        form.setCurrentPassword(null);
        form.setNewPassword(null);
        form.setConfirmPassword(null);
        return page(model, user, ProfileForm.from(user), form);
    }

    private String page(Model model, AppUser user, ProfileForm profile, PasswordChangeForm passwordForm) {
        model.addAttribute("account", user);
        model.addAttribute("profile", profile);
        model.addAttribute("passwordForm", passwordForm);
        return "profile/index";
    }
}
