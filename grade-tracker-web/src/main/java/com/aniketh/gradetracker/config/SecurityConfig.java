package com.aniketh.gradetracker.config;

import com.aniketh.gradetracker.service.AppUserService;
import com.vaadin.flow.spring.security.VaadinWebSecurity;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Spring Security configuration for the Vaadin application.
 *
 * Registration, health probe and login are public. All application pages
 * require a successfully authenticated user. Includes per-username login
 * attempt throttling.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig extends VaadinWebSecurity {

    private static final int MAX_FAILED_ATTEMPTS = 10;

    private final ConcurrentHashMap<String, AtomicInteger> failedAttempts = new ConcurrentHashMap<>();
    private final ScheduledExecutorService cleanupExecutor =
            Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "login-rate-limit-cleanup");
                thread.setDaemon(true);
                return thread;
            });

    @PostConstruct
    void startCleanupSchedule() {
        cleanupExecutor.scheduleWithFixedDelay(
                failedAttempts::clear, 15, 15, TimeUnit.MINUTES);
    }

    @PreDestroy
    void stopCleanupSchedule() {
        cleanupExecutor.shutdownNow();
    }

    /**
     * PasswordEncoder is created without requiring AppUserService.
     * This prevents the previous SecurityConfig -> AppUserService ->
     * PasswordEncoder -> SecurityConfig circular dependency.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /**
     * Connects Spring Security to AppUserService after both the service and
     * PasswordEncoder beans have been created, enforcing per-username
     * failed-attempt throttling.
     */
    @Bean
    public AuthenticationProvider authenticationProvider(
            AppUserService appUserService,
            PasswordEncoder passwordEncoder) {

        DaoAuthenticationProvider delegate = new DaoAuthenticationProvider();
        delegate.setUserDetailsService(appUserService);
        delegate.setPasswordEncoder(passwordEncoder);

        return new AuthenticationProvider() {
            @Override
            public Authentication authenticate(Authentication authentication)
                    throws AuthenticationException {
                String rawName = authentication == null ? null : authentication.getName();
                String key = rawName == null ? "" : rawName.trim().toLowerCase(Locale.ROOT);

                AtomicInteger counter = failedAttempts.get(key);
                if (!key.isEmpty() && counter != null && counter.get() >= MAX_FAILED_ATTEMPTS) {
                    throw new BadCredentialsException("Bad credentials");
                }

                try {
                    Authentication authenticated = delegate.authenticate(authentication);
                    if (!key.isEmpty()) {
                        failedAttempts.remove(key);
                    }
                    return authenticated;
                } catch (AuthenticationException ex) {
                    if (!key.isEmpty()) {
                        failedAttempts
                                .computeIfAbsent(key, ignored -> new AtomicInteger(0))
                                .incrementAndGet();
                    }
                    throw ex;
                }
            }

            @Override
            public boolean supports(Class<?> authentication) {
                return delegate.supports(authentication);
            }
        };
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(
                (AuthorizeHttpRequestsConfigurer<HttpSecurity>
                        .AuthorizationManagerRequestMatcherRegistry registry) ->
                        registry.requestMatchers(
                                "/register",
                                "/register/**",
                                "/actuator/health/**"
                        ).permitAll()
        );

        super.configure(http);
        setLoginView(http, "/login", "/login?signedout");
    }
}
