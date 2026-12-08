package com.aniketh.gradetracker.repository;

import com.aniketh.gradetracker.model.AppUser;
import com.aniketh.gradetracker.model.UserSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Database access for each user's own subject list.
 * Every method is scoped to one AppUser, so accounts never see each other's subjects.
 */
public interface UserSubjectRepository extends JpaRepository<UserSubject, Long> {

    List<UserSubject> findAllByOwnerOrderByDisplayNameAsc(AppUser owner);

    Optional<UserSubject> findByOwnerAndNameKey(AppUser owner, String nameKey);

    Optional<UserSubject> findByIdAndOwner(Long id, AppUser owner);

    boolean existsByOwnerAndNameKey(AppUser owner, String nameKey);

    long countByOwner(AppUser owner);

    @Modifying
    @Query("delete from UserSubject s where s.owner = :owner")
    void deleteAllForOwner(@Param("owner") AppUser owner);

    @Modifying
    @Query("delete from UserSubject s where s.owner = :owner and s.id in :ids")
    int deleteByOwnerAndIdIn(
            @Param("owner") AppUser owner,
            @Param("ids") Collection<Long> ids);
}
