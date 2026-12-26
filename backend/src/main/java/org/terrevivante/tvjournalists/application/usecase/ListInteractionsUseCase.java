package org.terrevivante.tvjournalists.application.usecase;

import org.terrevivante.tvjournalists.application.readmodel.InteractionView;

import java.util.List;
import java.util.UUID;

public interface ListInteractionsUseCase {
    List<InteractionView> listByJournalist(UUID journalistId);
}
