package edu.sst.peertutoringexchange.repository;

import edu.sst.peertutoringexchange.entity.TutoringOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TutoringOfferRepository extends JpaRepository<TutoringOffer, Long> {

    /** Whole-tag, case-insensitive match; each listing returned once. */
    @Query("select distinct o from TutoringOffer o join o.tags t "
            + "where lower(t) = lower(:tag) order by o.id")
    List<TutoringOffer> findDistinctByTag(@Param("tag") String tag);

    /** Derived query over the {@code owner} relationship's id. */
    List<TutoringOffer> findByOwner_Id(Long ownerId);
}
