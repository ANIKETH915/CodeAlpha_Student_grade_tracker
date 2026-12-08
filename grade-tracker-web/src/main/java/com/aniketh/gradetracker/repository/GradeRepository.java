package com.aniketh.gradetracker.repository;

import com.aniketh.gradetracker.model.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface GradeRepository extends JpaRepository<Grade, Long> {

    // All marks of one student
    List<Grade> findByStudent_StudentId(String studentId);

    // Used to stop duplicates: "Maths" and "maths" are the same subject for one student
    Optional<Grade> findByStudent_StudentIdAndSubjectNameIgnoreCase(String studentId, String subjectName);

    long countByStudent_StudentId(String studentId);

    // All marks of one subject (for subject-wise charts later)
    List<Grade> findBySubjectNameIgnoreCase(String subjectName);

    // Subject dropdown in the UI
    @Query("select distinct g.subjectName from Grade g order by g.subjectName")
    List<String> findDistinctSubjectNames();
}
