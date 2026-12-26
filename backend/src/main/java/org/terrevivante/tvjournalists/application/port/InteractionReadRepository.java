package org.terrevivante.tvjournalists.application.port;

import org.terrevivante.tvjournalists.application.readmodel.InteractionView;

import java.util.List;
import java.util.UUID;

public interface InteractionReadRepository {
    /** Interactions of the journalist, most recent first. */
    List<InteractionView> findByJournalistId(UUID journalistId);
}
