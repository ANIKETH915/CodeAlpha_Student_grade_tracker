package com.aniketh.gradetracker.repository;

import com.aniketh.gradetracker.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Database access for application users.
 * Email is the login identifier and is stored normalized/lowercase.
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);
}
