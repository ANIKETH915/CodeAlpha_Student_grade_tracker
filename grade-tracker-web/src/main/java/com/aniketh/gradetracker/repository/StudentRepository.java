package com.aniketh.gradetracker.repository;

import com.aniketh.gradetracker.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, String> {

    // Search box: matches part of the ID or part of the name, ignoring upper/lower case
    List<Student> findByStudentIdContainingIgnoreCaseOrStudentNameContainingIgnoreCase(
            String idPart, String namePart);

    // For duplicate-ID check when adding a student ("cs101" and "CS101" count as the same)
    boolean existsByStudentIdIgnoreCase(String studentId);
}
