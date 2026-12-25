package org.terrevivante.tvjournalists.infrastructure.persistence.springdata;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.InteractionLogEntity;

import java.util.UUID;

public interface SpringDataInteractionLogRepository extends JpaRepository<InteractionLogEntity, UUID> {

    /** Bulk delete: one statement, instead of loading then deleting each log. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from InteractionLogEntity l where l.journalistId = :journalistId")
    void deleteByJournalistId(@Param("journalistId") UUID journalistId);
}
