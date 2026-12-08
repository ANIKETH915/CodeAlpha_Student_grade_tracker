package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.repository.AppUserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Handles account registration and supplies users to Spring Security.
 *
 * Passwords are encoded with BCrypt through the PasswordEncoder bean that will
 * be defined in SecurityConfig. Plain-text passwords are never stored.
 */
@Service
@Transactional
public class AppUserService implements UserDetailsService {

    private static final Pattern NAME_PATTERN =
            Pattern.compile("^[\\p{L}][\\p{L} .'-]{1,99}$");

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                    "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
                    Pattern.CASE_INSENSITIVE
            );

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Creates a new account after validating all registration fields.
     */
    public AppUser register(
            String fullName,
            String email,
            String password,
            String confirmPassword) {

        String cleanName = cleanName(fullName);
        String normalizedEmail = normalizeEmail(email);

        validateName(cleanName);
        validateEmail(normalizedEmail);
        validatePassword(password);

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Password and confirm password do not match.");
        }

        if (appUserRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "We could not create an account with these details. Try a different email or sign in.");
        }

        AppUser user = new AppUser(
                cleanName,
                normalizedEmail,
                passwordEncoder.encode(password)
        );

        try {
            return appUserRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            // Also protects against two registration requests arriving together.
            throw new IllegalArgumentException(
                    "We could not create an account with these details. Try a different email or sign in.");
        }
    }

    /**
     * Used by Spring Security during login.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        String normalizedEmail = normalizeEmail(email);

        AppUser user = appUserRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No account exists with this email."));

        return User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .roles("USER")
                .disabled(!user.isEnabled())
                .build();
    }

    @Transactional(readOnly = true)
    public Optional<AppUser> findByEmail(String email) {
        return appUserRepository.findByEmail(normalizeEmail(email));
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return appUserRepository.existsByEmail(normalizeEmail(email));
    }

    private static void validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        if (!NAME_PATTERN.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Full name must be 2-100 characters and contain only letters, spaces, apostrophes, dots or hyphens.");
        }
    }

    private static void validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        if (email.length() > 160 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(
                    "Enter a valid email address.");
        }
    }

    private static void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }

        if (password.length() < 8 || password.length() > 72) {
            throw new IllegalArgumentException(
                    "Password must be between 8 and 72 characters.");
        }

        boolean hasLetter = password.chars().anyMatch(Character::isLetter);
        boolean hasDigit = password.chars().anyMatch(Character::isDigit);

        if (!hasLetter || !hasDigit) {
            throw new IllegalArgumentException(
                    "Password must contain at least one letter and one number.");
        }
    }

    private static String cleanName(String value) {
        if (value == null) {
            return null;
        }

        return value.trim().replaceAll("\\s+", " ");
    }

    private static String normalizeEmail(String value) {
        if (value == null) {
            return "";
        }

        return value.trim().toLowerCase(Locale.ROOT);
    }
}
