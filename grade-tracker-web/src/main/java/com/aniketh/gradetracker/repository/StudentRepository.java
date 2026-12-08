package com.aniketh.gradetracker.repository;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    List<Student> findAllByOwnerOrderByStudentIdAsc(AppUser owner);

    Optional<Student> findByOwnerAndStudentIdIgnoreCase(
            AppUser owner, String studentId);

    boolean existsByOwnerAndStudentIdIgnoreCase(
            AppUser owner, String studentId);

    long countByOwner(AppUser owner);

    @Query("""
            select s from Student s
            where s.owner = :owner
              and (lower(s.studentId) like lower(concat('%',:text,'%'))
                or lower(s.studentName) like lower(concat('%',:text,'%')))
            order by s.studentId asc
            """)
    List<Student> searchForOwner(
            @Param("owner") AppUser owner,
            @Param("text") String text);

    @Query("""
            select s from Student s
            where s.id = :databaseId and s.owner = :owner
            """)
    Optional<Student> findOwnedByDatabaseId(
            @Param("databaseId") Long databaseId,
            @Param("owner") AppUser owner);

    @Modifying
    @Query("delete from Student s where s.owner = :owner and s.id in :ids")
    int deleteByOwnerAndIdIn(
            @Param("owner") AppUser owner,
            @Param("ids") Collection<Long> ids);
}
