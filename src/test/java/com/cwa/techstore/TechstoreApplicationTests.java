package com.cwa.techstore;

import com.cwa.techstore.product.Product;
import com.cwa.techstore.product.ProductRepository;
import com.cwa.techstore.product.ProductType;
import com.cwa.techstore.user.AppUser;
import com.cwa.techstore.user.Role;
import com.cwa.techstore.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TechstoreApplicationTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    ProductRepository products;
    @Autowired
    UserRepository users;
    @Autowired
    PasswordEncoder passwordEncoder;

    Product laptop;

    @BeforeEach
    void setUp() {
        Product product = new Product();
        product.setProductType(ProductType.LAPTOP);
        product.setBrand("Apple");
        product.setModel("MacBook Pro 14");
        product.setPrice(new BigDecimal("1999.00"));
        product.setYear(2025);
        laptop = products.save(product);
    }

    // --- Security ---------------------------------------------------------------------------------------------

    @Test
    void anonymousUsersAreSentToLogin() throws Exception {
        mvc.perform(get("/products")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Sign in to TechStore")));
    }

    @Test
    void onlyHealthAndInfoActuatorEndpointsAreExposed() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/env").with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
    }

    @Test
    void securityHeadersAreSent() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    void initialAdminCanSignInWithUsernameOrEmail() throws Exception {
        mvc.perform(formLogin().user("admin").password("admin-test-password"))
                .andExpect(authenticated().withRoles("ADMIN"))
                .andExpect(redirectedUrl("/products"));
        mvc.perform(formLogin().user("ADMIN@techstore.local").password("admin-test-password"))
                .andExpect(authenticated().withUsername("admin"));
        assertThat(users.findByUsername("admin").orElseThrow().getLastLoginAt()).isNotNull();
    }

    @Test
    void accountIsLockedAfterRepeatedFailures() throws Exception {
        createUser("bob", Role.VIEWER, "correct-horse");
        for (int i = 0; i < 5; i++) {
            mvc.perform(formLogin().user("bob").password("wrong"))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?error"));
        }
        mvc.perform(formLogin().user("bob").password("correct-horse"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?locked"));
    }

    @Test
    void disabledAccountsCanNotSignIn() throws Exception {
        AppUser bob = createUser("bob", Role.VIEWER, "correct-horse");
        bob.setEnabled(false);
        mvc.perform(formLogin().user("bob").password("correct-horse"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?disabled"));
    }

    // --- Products ---------------------------------------------------------------------------------------------

    @Test
    @WithMockUser(roles = "VIEWER")
    void viewersCanBrowseButNotChangeProducts() throws Exception {
        mvc.perform(get("/products"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MacBook Pro 14")))
                .andExpect(content().string(containsString("1 999,00 €")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("New product"))));
        mvc.perform(get("/products/new")).andExpect(status().isForbidden());
        mvc.perform(post("/products/{id}/delete", laptop.getId()).with(csrf())).andExpect(status().isForbidden());
        assertThat(products.existsById(laptop.getId())).isTrue();
    }

    @Test
    @WithMockUser(roles = "VIEWER")
    void productsCanBeSearchedAndFiltered() throws Exception {
        mvc.perform(get("/products").param("q", "macbook").param("type", "LAPTOP").param("sort", "PRICE_DESC"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("MacBook Pro 14")));
        mvc.perform(get("/products").param("q", "pixel"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No matching products")));
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void managersCanCreateUpdateAndDeleteProducts() throws Exception {
        mvc.perform(post("/products").with(csrf())
                        .param("productType", "SMARTPHONE").param("brand", " Google ").param("model", "Pixel 10")
                        .param("price", "799.00").param("year", "2025"))
                .andExpect(redirectedUrl("/products"))
                .andExpect(flash().attribute("flashSuccess", "Google Pixel 10 was added."));

        mvc.perform(get("/products/{id}/edit", laptop.getId())).andExpect(status().isOk());
        mvc.perform(post("/products/{id}", laptop.getId()).with(csrf())
                        .param("productType", "LAPTOP").param("brand", "Apple").param("model", "MacBook Air")
                        .param("price", "1199.99").param("year", "2025"))
                .andExpect(redirectedUrl("/products"));
        assertThat(products.findById(laptop.getId()).orElseThrow().getModel()).isEqualTo("MacBook Air");

        mvc.perform(post("/products/{id}/delete", laptop.getId()).with(csrf()))
                .andExpect(redirectedUrl("/products"));
        assertThat(products.existsById(laptop.getId())).isFalse();
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void invalidProductsAreRejectedWithMessages() throws Exception {
        mvc.perform(post("/products").with(csrf())
                        .param("brand", "").param("model", "X").param("price", "-1").param("year", "3000"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("product", "productType", "brand", "price", "year"))
                .andExpect(content().string(containsString("Please correct the highlighted fields")));
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void unknownProductGives404() throws Exception {
        mvc.perform(get("/products/{id}/edit", 999_999)).andExpect(status().isNotFound());
    }

    // --- Users ------------------------------------------------------------------------------------------------

    @Test
    @WithMockUser(roles = "MANAGER")
    void onlyAdminsManageUsers() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminsCanCreateUsers() throws Exception {
        mvc.perform(get("/admin/users")).andExpect(status().isOk())
                .andExpect(content().string(containsString("@admin")));

        mvc.perform(post("/admin/users").with(csrf())
                        .param("username", "Jane.Doe").param("fullName", "Jane Doe").param("email", "Jane@Example.com")
                        .param("role", "MANAGER").param("enabled", "true")
                        .param("password", "s3cure-pass").param("confirmPassword", "s3cure-pass"))
                .andExpect(redirectedUrl("/admin/users"));

        AppUser jane = users.findByUsername("jane.doe").orElseThrow();
        assertThat(jane.getEmail()).isEqualTo("jane@example.com");
        assertThat(jane.getRole()).isEqualTo(Role.MANAGER);
        assertThat(passwordEncoder.matches("s3cure-pass", jane.getPasswordHash())).isTrue();
        assertThat(jane.getPasswordHash()).startsWith("{bcrypt}");
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void userFormRejectsDuplicatesAndBadPasswords() throws Exception {
        mvc.perform(post("/admin/users").with(csrf())
                        .param("username", "ADMIN").param("fullName", "Other").param("email", "other@example.com")
                        .param("role", "VIEWER").param("password", "short").param("confirmPassword", "different"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("user", "password", "confirmPassword"));

        mvc.perform(post("/admin/users").with(csrf())
                        .param("username", "ADMIN").param("fullName", "Other").param("email", "other@example.com")
                        .param("role", "VIEWER").param("password", "long-enough").param("confirmPassword", "long-enough"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrorCode("user", "username", "conflict"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminsCanNotLockThemselvesOut() throws Exception {
        AppUser admin = users.findByUsername("admin").orElseThrow();

        mvc.perform(post("/admin/users/{id}/delete", admin.getId()).with(csrf()))
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attribute("flashError", "You can not delete your own account."));

        mvc.perform(post("/admin/users/{id}", admin.getId()).with(csrf())
                        .param("fullName", "Administrator").param("email", admin.getEmail())
                        .param("role", "VIEWER").param("enabled", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("formError", "You can not change your own role."));

        assertThat(users.findByUsername("admin").orElseThrow().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminsCanDisableResetAndDeleteOtherUsers() throws Exception {
        AppUser bob = createUser("bob", Role.VIEWER, "correct-horse");

        mvc.perform(post("/admin/users/{id}", bob.getId()).with(csrf())
                        .param("fullName", "Bob Martin").param("email", "bob@example.com")
                        .param("role", "MANAGER").param("_enabled", "on")
                        .param("newPassword", "brand-new-pass").param("confirmPassword", "brand-new-pass"))
                .andExpect(redirectedUrl("/admin/users"));
        AppUser updated = users.findByUsername("bob").orElseThrow();
        assertThat(updated.isEnabled()).isFalse();
        assertThat(updated.getRole()).isEqualTo(Role.MANAGER);
        assertThat(passwordEncoder.matches("brand-new-pass", updated.getPasswordHash())).isTrue();

        mvc.perform(post("/admin/users/{id}/delete", bob.getId()).with(csrf()))
                .andExpect(flash().attribute("flashSuccess", "User bob was deleted."));
        assertThat(users.findByUsername("bob")).isEmpty();
    }

    // --- Profile ----------------------------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "bob", roles = "VIEWER")
    void usersCanChangeTheirOwnPassword() throws Exception {
        createUser("bob", Role.VIEWER, "correct-horse");
        mvc.perform(get("/profile")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Change password")));

        mvc.perform(post("/profile/password").with(csrf())
                        .param("currentPassword", "wrong").param("newPassword", "battery-staple")
                        .param("confirmPassword", "battery-staple"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("passwordForm", "currentPassword"));

        mvc.perform(post("/profile/password").with(csrf())
                        .param("currentPassword", "correct-horse").param("newPassword", "battery-staple")
                        .param("confirmPassword", "battery-staple"))
                .andExpect(redirectedUrl("/profile"));
        assertThat(passwordEncoder.matches("battery-staple", users.findByUsername("bob").orElseThrow().getPasswordHash())).isTrue();
    }

    private AppUser createUser(String username, Role role, String password) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setFullName(username.substring(0, 1).toUpperCase() + username.substring(1));
        user.setRole(role);
        user.setEnabled(true);
        user.setPasswordHash(passwordEncoder.encode(password));
        return users.save(user);
    }
}
