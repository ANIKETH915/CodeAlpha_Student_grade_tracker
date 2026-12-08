package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.repository.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Small helper around Spring Security.
 *
 * All student/grade/subject services will call this service so every database
 * query is automatically scoped to the logged-in user.
 */
@Service
public class CurrentUserService {

    private final AppUserRepository appUserRepository;

    public CurrentUserService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    /**
     * Returns the logged-in AppUser.
     * Throws a clear error if this is called before login.
     */
    public AppUser getCurrentUser() {
        String email = getCurrentUserEmail();

        return appUserRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(
                        "Logged-in user was not found in the database."));
    }

    /**
     * Returns the normalized email from the Spring Security session.
     */
    public String getCurrentUserEmail() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new IllegalStateException("No user is logged in.");
        }

        return normalizeEmail(authentication.getName());
    }

    /**
     * For UI checks where we do not want to throw an exception.
     */
    public boolean isLoggedIn() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getName() != null
                && !authentication.getName().isBlank()
                && !"anonymousUser".equals(authentication.getName());
    }

    private static String normalizeEmail(String value) {
        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT);
    }
}
