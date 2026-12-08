package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.repository.StudentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Student operations for the logged-in account.
 *
 * Every method resolves the current user first, so one account can never see
 * or change another account's students. The public method names are unchanged,
 * so the existing views keep working without edits.
 */
@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final CurrentUserService currentUserService;

    public StudentService(
            StudentRepository studentRepository,
            CurrentUserService currentUserService) {
        this.studentRepository = studentRepository;
        this.currentUserService = currentUserService;
    }

    // ------------------------------------------------------------------
    // Reads
    // ------------------------------------------------------------------

    /** All students of the logged-in user, ordered by their visible ID. */
    @Transactional(readOnly = true)
    public List<Student> findAll() {
        return studentRepository.findAllByOwnerOrderByStudentIdAsc(currentUser());
    }

    /** Search by visible ID or name inside the logged-in user's records. */
    @Transactional(readOnly = true)
    public List<Student> search(String text) {
        if (text == null || text.isBlank()) {
            return findAll();
        }
        return studentRepository.searchForOwner(currentUser(), text.trim());
    }

    /** One student by visible ID, for example "CS101". */
    @Transactional(readOnly = true)
    public Optional<Student> findById(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return Optional.empty();
        }
        return studentRepository.findByOwnerAndStudentIdIgnoreCase(
                currentUser(), studentId.trim());
    }

    /** One student by internal database ID, only if this user owns it. */
    @Transactional(readOnly = true)
    public Optional<Student> findByDatabaseId(Long databaseId) {
        if (databaseId == null) {
            return Optional.empty();
        }
        return studentRepository.findOwnedByDatabaseId(databaseId, currentUser());
    }

    /** How many students this user has. */
    @Transactional(readOnly = true)
    public long count() {
        return studentRepository.countByOwner(currentUser());
    }

    /** True if this user already has a student with that visible ID. */
    @Transactional(readOnly = true)
    public boolean exists(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return false;
        }
        return studentRepository.existsByOwnerAndStudentIdIgnoreCase(
                currentUser(), studentId.trim());
    }

    // ------------------------------------------------------------------
    // Writes
    // ------------------------------------------------------------------

    /** Creates a student for the logged-in user. */
    public Student create(String studentId, String studentName) {
        InputValidator.validateStudentId(studentId);
        InputValidator.validateName(studentName);

        AppUser owner = currentUser();
        String cleanId = studentId.trim();

        if (studentRepository.existsByOwnerAndStudentIdIgnoreCase(owner, cleanId)) {
            throw new IllegalArgumentException(
                    "A student with ID " + cleanId + " already exists in your records.");
        }

        try {
            return studentRepository.saveAndFlush(
                    new Student(owner, cleanId, studentName));
        } catch (DataIntegrityViolationException ex) {
            throw new IllegalArgumentException(
                    "A student with ID " + cleanId + " already exists in your records.");
        }
    }

    /**
     * Creates the student only if this user does not have that ID yet.
     * Used by the import feature, where the same ID can appear many times.
     */
    public Student createIfMissing(String studentId, String studentName) {
        return findById(studentId).orElseGet(() -> create(studentId, studentName));
    }

    /** Renames a student. The visible ID never changes. */
    public Student updateName(String studentId, String newName) {
        InputValidator.validateName(newName);

        Student student = findById(studentId).orElseThrow(() ->
                new IllegalArgumentException(
                        "Student " + studentId + " was not found in your records."));

        student.setStudentName(newName);
        return studentRepository.saveAndFlush(student);
    }

    /** Deletes a student and, through the database cascade, all their marks. */
    public void delete(String studentId) {
        Student student = findById(studentId).orElseThrow(() ->
                new IllegalArgumentException(
                        "Student " + studentId + " was not found in your records."));

        studentRepository.delete(student);
    }

    /** Deletes every student of the logged-in user. Used by "reset my data". */
    public long deleteAllOfCurrentUser() {
        List<Student> students =
                studentRepository.findAllByOwnerOrderByStudentIdAsc(currentUser());
        studentRepository.deleteAll(students);
        return students.size();
    }

    /** Bulk-deletes students by internal IDs owned by the logged-in user, in chunks of 500. */
    public int deleteMany(Collection<Long> ids) {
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
            totalDeleted += studentRepository.deleteByOwnerAndIdIn(
                    owner, cleanIds.subList(start, end));
        }
        return totalDeleted;
    }

    // ------------------------------------------------------------------
    // Helper
    // ------------------------------------------------------------------

    private AppUser currentUser() {
        return currentUserService.getCurrentUser();
    }
}
