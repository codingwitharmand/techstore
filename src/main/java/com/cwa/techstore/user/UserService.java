package com.cwa.techstore.user;

import com.cwa.techstore.common.FieldConflictException;
import com.cwa.techstore.common.NotFoundException;
import com.cwa.techstore.common.OperationNotAllowedException;
import com.cwa.techstore.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    public static final int PAGE_SIZE = 10;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;
    private final AppProperties properties;

    public Page<AppUser> search(String query, int page) {
        String pattern = StringUtils.hasText(query) ? "%" + escapeLike(normalize(query)) + "%" : null;
        return userRepository.search(pattern, PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("username")));
    }

    public AppUser get(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User " + id + " does not exist"));
    }

    public AppUser getByUsername(String username) {
        return userRepository.findByUsername(normalize(username))
                .orElseThrow(() -> new NotFoundException("User " + username + " does not exist"));
    }

    /** Finds an account by username or email, as typed in the login form. */
    public Optional<AppUser> findByLogin(String login) {
        if (!StringUtils.hasText(login)) {
            return Optional.empty();
        }
        String value = normalize(login);
        return userRepository.findByUsername(value).or(() -> userRepository.findByEmail(value));
    }

    public long count() {
        return userRepository.count();
    }

    @Transactional
    public AppUser create(UserCreateForm form) {
        String username = normalize(form.getUsername());
        String email = normalize(form.getEmail());
        if (userRepository.existsByUsername(username)) {
            throw new FieldConflictException("username", "This username is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new FieldConflictException("email", "Another account already uses this email");
        }
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(form.getFullName().trim());
        user.setRole(form.getRole());
        user.setEnabled(form.isEnabled());
        user.setPasswordHash(passwordEncoder.encode(form.getPassword()));
        AppUser saved = userRepository.save(user);
        log.info("User '{}' created with role {}", saved.getUsername(), saved.getRole());
        return saved;
    }

    @Transactional
    public AppUser update(Long id, UserEditForm form, String actingUsername) {
        AppUser user = get(id);
        String email = normalize(form.getEmail());
        if (userRepository.existsByEmailAndIdNot(email, id)) {
            throw new FieldConflictException("email", "Another account already uses this email");
        }

        boolean self = user.getUsername().equals(normalize(actingUsername));
        boolean roleChanged = user.getRole() != form.getRole();
        boolean disabling = user.isEnabled() && !form.isEnabled();
        if (self && roleChanged) {
            throw new OperationNotAllowedException("You can not change your own role.");
        }
        if (self && disabling) {
            throw new OperationNotAllowedException("You can not disable your own account.");
        }
        if ((roleChanged || disabling) && isLastActiveAdmin(user)) {
            throw new OperationNotAllowedException("At least one active administrator is required.");
        }

        user.setFullName(form.getFullName().trim());
        user.setEmail(email);
        user.setRole(form.getRole());
        user.setEnabled(form.isEnabled());
        boolean passwordChanged = StringUtils.hasLength(form.getNewPassword());
        if (passwordChanged) {
            user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
            clearLock(user);
        }
        if (!self && (roleChanged || disabling || passwordChanged)) {
            // Make the change effective now rather than at the user's next login.
            expireSessions(user.getUsername());
        }
        log.info("User '{}' updated by '{}' (role={}, enabled={}, passwordReset={})",
                user.getUsername(), actingUsername, user.getRole(), user.isEnabled(), passwordChanged);
        return user;
    }

    @Transactional
    public AppUser delete(Long id, String actingUsername) {
        AppUser user = get(id);
        if (user.getUsername().equals(normalize(actingUsername))) {
            throw new OperationNotAllowedException("You can not delete your own account.");
        }
        if (isLastActiveAdmin(user)) {
            throw new OperationNotAllowedException("At least one active administrator is required.");
        }
        userRepository.delete(user);
        expireSessions(user.getUsername());
        log.info("User '{}' deleted by '{}'", user.getUsername(), actingUsername);
        return user;
    }

    @Transactional
    public AppUser unlock(Long id) {
        AppUser user = get(id);
        clearLock(user);
        return user;
    }

    @Transactional
    public AppUser updateProfile(String username, ProfileForm form) {
        AppUser user = getByUsername(username);
        String email = normalize(form.getEmail());
        if (userRepository.existsByEmailAndIdNot(email, user.getId())) {
            throw new FieldConflictException("email", "Another account already uses this email");
        }
        user.setFullName(form.getFullName().trim());
        user.setEmail(email);
        return user;
    }

    @Transactional
    public void changePassword(String username, PasswordChangeForm form) {
        AppUser user = getByUsername(username);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new FieldConflictException("currentPassword", "Your current password is not correct");
        }
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        log.info("User '{}' changed their password", user.getUsername());
    }

    @Transactional
    public void recordSuccessfulLogin(String username) {
        findByLogin(username).ifPresent(user -> {
            clearLock(user);
            user.setLastLoginAt(Instant.now());
        });
    }

    @Transactional
    public void recordFailedLogin(String login) {
        findByLogin(login).ifPresent(user -> {
            AppProperties.Login policy = properties.login();
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= policy.maxFailedAttempts()) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(Instant.now().plus(policy.lockDuration()));
                log.warn("User '{}' locked for {} after {} failed logins",
                        user.getUsername(), policy.lockDuration(), attempts);
            }
        });
    }

    /** Creates the first administrator; used when the database has no users yet. */
    @Transactional
    public AppUser createInitialAdmin(String username, String email, String fullName, String rawPassword) {
        AppUser user = new AppUser();
        user.setUsername(normalize(username));
        user.setEmail(normalize(email));
        user.setFullName(fullName);
        user.setRole(Role.ADMIN);
        user.setEnabled(true);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        return userRepository.save(user);
    }

    private boolean isLastActiveAdmin(AppUser user) {
        return user.getRole() == Role.ADMIN && user.isEnabled()
                && userRepository.countByRoleAndEnabledTrue(Role.ADMIN) <= 1;
    }

    private static void clearLock(AppUser user) {
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
    }

    private void expireSessions(String username) {
        sessionRegistry.getAllPrincipals().stream()
                .filter(principal -> principal instanceof UserDetails details && details.getUsername().equals(username))
                .flatMap(principal -> sessionRegistry.getAllSessions(principal, false).stream())
                .forEach(session -> session.expireNow());
    }

    private static String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
