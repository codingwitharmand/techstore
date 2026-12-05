package com.cwa.techstore.user;

import com.cwa.techstore.common.FieldConflictException;
import com.cwa.techstore.common.Flash;
import com.cwa.techstore.common.OperationNotAllowedException;
import com.cwa.techstore.common.PageLinks;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class UserAdminController {

    private static final String LIST = "redirect:/admin/users";

    private final UserService userService;

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page,
                       HttpServletRequest request,
                       Model model) {
        model.addAttribute("users", userService.search(q, page));
        model.addAttribute("q", q);
        model.addAttribute("pageBaseUrl", PageLinks.baseUrl(request));
        return "users/list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        return createForm(model, new UserCreateForm());
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("user") UserCreateForm form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        form.validatePassword(result);
        if (result.hasErrors()) {
            return createForm(model, form);
        }
        try {
            AppUser user = userService.create(form);
            Flash.success(redirect, "User " + user.getUsername() + " was created.");
            return LIST;
        } catch (FieldConflictException e) {
            result.rejectValue(e.getField(), "conflict", e.getMessage());
            return createForm(model, form);
        }
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        AppUser user = userService.get(id);
        return editForm(model, UserEditForm.from(user), user);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("user") UserEditForm form, BindingResult result,
                         @AuthenticationPrincipal UserDetails principal, Model model, RedirectAttributes redirect) {
        AppUser existing = userService.get(id);
        form.validatePassword(result);
        if (result.hasErrors()) {
            return editForm(model, form, existing);
        }
        try {
            AppUser user = userService.update(id, form, principal.getUsername());
            Flash.success(redirect, "User " + user.getUsername() + " was updated.");
            return LIST;
        } catch (FieldConflictException e) {
            result.rejectValue(e.getField(), "conflict", e.getMessage());
            return editForm(model, form, existing);
        } catch (OperationNotAllowedException e) {
            model.addAttribute("formError", e.getMessage());
            return editForm(model, form, existing);
        }
    }

    @PostMapping("/{id}/unlock")
    public String unlock(@PathVariable Long id, RedirectAttributes redirect) {
        AppUser user = userService.unlock(id);
        Flash.success(redirect, "User " + user.getUsername() + " was unlocked.");
        return LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @AuthenticationPrincipal UserDetails principal,
                         RedirectAttributes redirect) {
        try {
            AppUser user = userService.delete(id, principal.getUsername());
            Flash.success(redirect, "User " + user.getUsername() + " was deleted.");
        } catch (OperationNotAllowedException e) {
            Flash.error(redirect, e.getMessage());
        }
        return LIST;
    }

    private String createForm(Model model, UserCreateForm form) {
        model.addAttribute("user", form);
        model.addAttribute("existing", null);
        model.addAttribute("roles", Role.values());
        return "users/form";
    }

    private String editForm(Model model, UserEditForm form, AppUser existing) {
        model.addAttribute("user", form);
        model.addAttribute("existing", existing);
        model.addAttribute("roles", Role.values());
        return "users/form";
    }
}
