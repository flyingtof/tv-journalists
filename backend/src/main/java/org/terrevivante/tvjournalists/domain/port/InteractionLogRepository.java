package org.terrevivante.tvjournalists.domain.port;

import org.terrevivante.tvjournalists.domain.model.InteractionLog;

import java.util.List;
import java.util.UUID;

/**
 * Port d'écriture de l'historique des interactions avec les journalistes.
 */
public interface InteractionLogRepository {
    InteractionLog save(InteractionLog interactionLog);
    void deleteByJournalistId(UUID journalistId);

    /** Whether the journalist has interactions linked to an activity outside {@code activityIds}. */
    boolean existsLinkedToActivityNotIn(UUID journalistId, List<UUID> activityIds);
}
