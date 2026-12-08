package com.aniketh.gradetracker.service;

import com.aniketh.gradetracker.model.Student;
import com.aniketh.gradetracker.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Add, edit, delete and search students.
 * Validation errors are thrown as IllegalArgumentException; the views show the message.
 */
@Service
@Transactional
public class StudentService {

    private static final Sort BY_ID = Sort.by("studentId");

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public List<Student> findAll() {
        return studentRepository.findAll(BY_ID);
    }

    /** Blank search text returns everyone. */
    @Transactional(readOnly = true)
    public List<Student> search(String text) {
        if (text == null || text.isBlank()) {
            return findAll();
        }
        String q = text.trim();
        List<Student> found = studentRepository
                .findByStudentIdContainingIgnoreCaseOrStudentNameContainingIgnoreCase(q, q);
        found.sort((a, b) -> a.getStudentId().compareToIgnoreCase(b.getStudentId()));
        return found;
    }

    @Transactional(readOnly = true)
    public Optional<Student> findById(String studentId) {
        if (studentId == null || studentId.isBlank()) {
            return Optional.empty();
        }
        return studentRepository.findById(studentId.trim());
    }

    @Transactional(readOnly = true)
    public long count() {
        return studentRepository.count();
    }

    public Student create(String studentId, String studentName) {
        String id = studentId == null ? null : studentId.trim();
        String name = clean(studentName);

        InputValidator.validateStudentId(id);
        InputValidator.validateName(name);

        if (studentRepository.existsByStudentIdIgnoreCase(id)) {
            throw new IllegalArgumentException("Student ID " + id + " already exists.");
        }
        return studentRepository.save(new Student(id, name));
    }

    /** The ID can never change, only the name. */
    public Student updateName(String studentId, String newName) {
        String name = clean(newName);
        InputValidator.validateName(name);

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student " + studentId + " not found."));
        student.setStudentName(name);
        return studentRepository.save(student);
    }

    /** Grades of this student are removed by the database (ON DELETE CASCADE). */
    public void delete(String studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new IllegalArgumentException("Student " + studentId + " not found.");
        }
        studentRepository.deleteById(studentId);
    }

    // Trim and collapse repeated spaces: "  Ravi   Kumar " becomes "Ravi Kumar"
    private static String clean(String name) {
        return name == null ? null : name.trim().replaceAll("\\s+", " ");
    }
}
