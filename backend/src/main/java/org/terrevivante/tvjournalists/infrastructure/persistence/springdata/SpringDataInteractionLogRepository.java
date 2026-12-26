package org.terrevivante.tvjournalists.infrastructure.persistence.springdata;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.terrevivante.tvjournalists.application.readmodel.InteractionView;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.InteractionLogEntity;

import java.util.List;
import java.util.UUID;

public interface SpringDataInteractionLogRepository extends JpaRepository<InteractionLogEntity, UUID> {

    @Query("""
        select new org.terrevivante.tvjournalists.application.readmodel.InteractionView(
            l.id, l.date, l.description, l.activityId, u.username, l.createdAt)
        from InteractionLogEntity l
        left join ApplicationUserEntity u on u.id = l.createdBy
        where l.journalistId = :journalistId
        order by l.date desc, l.createdAt desc
        """)
    List<InteractionView> findViewsByJournalistId(@Param("journalistId") UUID journalistId);

    /** Bulk delete: one statement, instead of loading then deleting each log. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from InteractionLogEntity l where l.journalistId = :journalistId")
    void deleteByJournalistId(@Param("journalistId") UUID journalistId);

    @Query("""
        select count(l) > 0
        from InteractionLogEntity l
        where l.journalistId = :journalistId
          and l.activityId is not null
          and l.activityId not in :activityIds
        """)
    boolean existsLinkedToActivityNotIn(@Param("journalistId") UUID journalistId,
                                        @Param("activityIds") List<UUID> activityIds);
}
