package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.UserSubject;
import com.aniketh.gradetracker.repository.AppUserRepository;
import com.aniketh.gradetracker.repository.UserSubjectRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Manages each user's own subject list.
 *
 * New users start with the default 5 subjects. They can delete those defaults
 * and add their own subjects from Settings. The grade form uses this service
 * for its subject dropdown.
 */
@Service
@Transactional
public class SubjectService {

    private static final Logger log = LoggerFactory.getLogger(SubjectService.class);

    private final UserSubjectRepository userSubjectRepository;
    private final CurrentUserService currentUserService;
    private final AppUserRepository appUserRepository;

    public SubjectService(
            UserSubjectRepository userSubjectRepository,
            CurrentUserService currentUserService,
            AppUserRepository appUserRepository) {
        this.userSubjectRepository = userSubjectRepository;
        this.currentUserService = currentUserService;
        this.appUserRepository = appUserRepository;
    }

    /**
     * Returns this user's subjects. If this is the first time the user is
     * opening the app, default subjects are created for that user first.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<UserSubject> findAllForCurrentUser() {
        return loadAllForCurrentUser();
    }

    /**
     * Returns display names only, for ComboBox dropdowns.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<String> subjectNamesForCurrentUser() {
        return loadAllForCurrentUser().stream()
                .map(UserSubject::getDisplayName)
                .toList();
    }

    /**
     * Adds a subject to the current user's subject list.
     */
    public UserSubject addSubject(String rawName) {
        String name = clean(rawName);
        validateSubjectName(name);

        AppUser owner = ensureDefaultsFor(currentUser());

        String key = key(name);
        if (userSubjectRepository.existsByOwnerAndNameKey(owner, key)) {
            throw new IllegalArgumentException(
                    "Subject \"" + name + "\" already exists in your list.");
        }

        try {
            return userSubjectRepository.saveAndFlush(new UserSubject(owner, name));
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException(
                    "Subject \"" + name + "\" already exists in your list.");
        }
    }

    /**
     * Adds the subject if it is not already in this user's list.
     * Used by import and grade save, so a newly typed subject becomes available
     * in the dropdown next time.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void addIfMissing(String rawName) {
        String name = clean(rawName);
        validateSubjectName(name);

        AppUser owner = ensureDefaultsFor(currentUser());

        String key = key(name);
        if (!userSubjectRepository.existsByOwnerAndNameKey(owner, key)) {
            try {
                userSubjectRepository.saveAndFlush(new UserSubject(owner, name));
            } catch (DataIntegrityViolationException ex) {
                log.warn("Subject '{}' was added concurrently: {}", name, ex.getMessage());
            }
        }
    }

    /**
     * Deletes a subject from the current user's dropdown list.
     *
     * Existing grade rows are NOT deleted. If a student already has marks for
     * this subject, those marks still appear in results and analytics. The user
     * can add the subject back later if needed.
     */
    public void deleteSubject(Long subjectId) {
        if (subjectId == null) {
            throw new IllegalArgumentException("Subject ID is required.");
        }

        AppUser owner = currentUser();

        UserSubject subject = userSubjectRepository.findByIdAndOwner(subjectId, owner)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Subject was not found in your account."));

        userSubjectRepository.delete(subject);
    }

    /** Bulk-deletes subjects from the logged-in user's dropdown list (marks stay). */
    public int deleteSubjects(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }

        AppUser owner = currentUser();
        List<Long> cleanIds = ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (cleanIds.isEmpty()) {
            return 0;
        }

        int totalDeleted = 0;
        for (int start = 0; start < cleanIds.size(); start += 500) {
            int end = Math.min(start + 500, cleanIds.size());
            totalDeleted += userSubjectRepository.deleteByOwnerAndIdIn(
                    owner, cleanIds.subList(start, end));
        }
        return totalDeleted;
    }

    /**
     * Recreates default subjects only when the user's subject list has not been initialized.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void ensureDefaultsForCurrentUser() {
        ensureDefaultsFor(currentUser());
    }

    /**
     * Deletes the current user's entire subject list. Used by reset data.
     */
    public void deleteAllForCurrentUser() {
        AppUser owner = currentUser();
        userSubjectRepository.deleteAllForOwner(owner);
        owner.setSubjectsInitialized(false);
        appUserRepository.save(owner);
    }

    private List<UserSubject> loadAllForCurrentUser() {
        AppUser owner = ensureDefaultsFor(currentUser());
        return userSubjectRepository.findAllByOwnerOrderByDisplayNameAsc(owner);
    }

    private AppUser ensureDefaultsFor(AppUser owner) {
        AppUser managedOwner = owner.getId() != null
                ? appUserRepository.findById(owner.getId()).orElse(owner)
                : owner;

        if (managedOwner.isSubjectsInitialized()) {
            return managedOwner;
        }

        if (userSubjectRepository.countByOwner(managedOwner) == 0) {
            for (String subject : GradeService.DEFAULT_SUBJECTS) {
                userSubjectRepository.save(new UserSubject(managedOwner, subject));
            }
        }

        managedOwner.setSubjectsInitialized(true);
        return appUserRepository.saveAndFlush(managedOwner);
    }

    private AppUser currentUser() {
        return currentUserService.getCurrentUser();
    }

    private static void validateSubjectName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Subject name is required.");
        }

        if (name.length() > 60) {
            throw new IllegalArgumentException(
                    "Subject name can be at most 60 characters.");
        }

        if (!name.matches("^[\\p{L}0-9][\\p{L}0-9 .&()'/-]{1,59}$")) {
            throw new IllegalArgumentException(
                    "Subject name must be 2-60 characters and can contain letters, numbers, spaces, &, (), apostrophe, slash or hyphen.");
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private static String key(String value) {
        return clean(value).toLowerCase(Locale.ROOT);
    }
}
