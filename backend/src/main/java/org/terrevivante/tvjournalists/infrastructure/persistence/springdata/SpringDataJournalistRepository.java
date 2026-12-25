package org.terrevivante.tvjournalists.infrastructure.persistence.springdata;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.JournalistEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataJournalistRepository
        extends JpaRepository<JournalistEntity, UUID>, JpaSpecificationExecutor<JournalistEntity> {

    @Override
    Page<JournalistEntity> findAll(Specification<JournalistEntity> spec, Pageable pageable);

    @Query("select distinct j from JournalistEntity j " +
           "left join fetch j.activities a " +
           "left join fetch a.media " +
           "where j.id in :ids")
    List<JournalistEntity> findWithActivitiesByIds(@Param("ids") List<UUID> ids);

    @Query("select distinct j from JournalistEntity j " +
           "left join fetch j.activities a " +
           "left join fetch a.media " +
           "where j.id = :id")
    Optional<JournalistEntity> findWithActivitiesById(@Param("id") UUID id);

    /*
     * Bulk deletion of a journalist and its activities: one statement per table instead of
     * loading the aggregate and letting the cascade delete each row. Interaction logs must be
     * deleted beforehand, as they reference both the journalist and its activities.
     */

    @Modifying(flushAutomatically = true)
    @Query(value = "delete from activity_themes where activity_id in "
        + "(select id from activity where journalist_id = :journalistId)", nativeQuery = true)
    void deleteActivityThemesByJournalistId(@Param("journalistId") UUID journalistId);

    @Modifying
    @Query("delete from ActivityEntity a where a.journalist.id = :journalistId")
    void deleteActivitiesByJournalistId(@Param("journalistId") UUID journalistId);

    @Modifying(clearAutomatically = true)
    @Query("delete from JournalistEntity j where j.id = :id")
    void deleteJournalistById(@Param("id") UUID id);
}
