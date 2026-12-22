package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TutorProfileRepository extends JpaRepository<TutorProfile, Long> {

    /** Used to enforce unique contact emails (case-insensitive). */
    Optional<TutorProfile> findByEmailIgnoreCase(String email);

    /** Whole-tag, case-insensitive match; each profile returned once. */
    @Query("select distinct p from TutorProfile p join p.tags t "
            + "where lower(t) = lower(:tag) order by p.id")
    List<TutorProfile> findDistinctByTag(@Param("tag") String tag);
}
