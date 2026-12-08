package com.aniketh.gradetracker.repository;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.Grade;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Database access for grades.
 *
 * Final application queries are scoped through Student.owner. This prevents
 * one account from reading, editing or deleting another account's marks.
 */
public interface GradeRepository extends JpaRepository<Grade, Long> {

    // ------------------------------------------------------------------
    // Owner-scoped methods used by the secured application
    // ------------------------------------------------------------------

    /**
     * Every grade belonging to the supplied user.
     */
    List<Grade> findAllByStudent_Owner(AppUser owner);

    /**
     * All marks of one student belonging to the supplied user.
     */
    List<Grade> findByStudent_OwnerAndStudent_StudentIdIgnoreCase(
            AppUser owner,
            String studentId
    );

    /**
     * Finds one subject mark while checking both the account and student ID.
     */
    Optional<Grade>
    findByStudent_OwnerAndStudent_StudentIdIgnoreCaseAndSubjectNameIgnoreCase(
            AppUser owner,
            String studentId,
            String subjectName
    );

    /**
     * Finds a grade by its internal ID only if it belongs to this user.
     */
    Optional<Grade> findByIdAndStudent_Owner(
            Long gradeId,
            AppUser owner
    );

    /**
     * Used before deleting a grade, preventing cross-account deletion.
     */
    boolean existsByIdAndStudent_Owner(
            Long gradeId,
            AppUser owner
    );

    /**
     * Count the marks recorded for one owned student.
     */
    long countByStudent_OwnerAndStudent_StudentIdIgnoreCase(
            AppUser owner,
            String studentId
    );

    /**
     * All marks for one subject inside one account.
     */
    List<Grade> findByStudent_OwnerAndSubjectNameIgnoreCase(
            AppUser owner,
            String subjectName
    );

    /**
     * Subject suggestions must only come from the current user's records.
     */
    @Query("""
            select distinct grade.subjectName
            from Grade grade
            where grade.student.owner = :owner
            order by grade.subjectName
            """)
    List<String> findDistinctSubjectNamesForOwner(
            @Param("owner") AppUser owner
    );

    @Modifying
    @Query("delete from Grade g where g.id in :ids and g.student.owner = :owner")
    int deleteByIdInAndOwner(
            @Param("ids") Collection<Long> ids,
            @Param("owner") AppUser owner
    );
}
