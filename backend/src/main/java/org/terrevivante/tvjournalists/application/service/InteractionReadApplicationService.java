package org.terrevivante.tvjournalists.application.service;

import org.terrevivante.tvjournalists.application.exception.JournalistNotFoundException;
import org.terrevivante.tvjournalists.application.port.InteractionReadRepository;
import org.terrevivante.tvjournalists.application.readmodel.InteractionView;
import org.terrevivante.tvjournalists.application.usecase.ListInteractionsUseCase;
import org.terrevivante.tvjournalists.domain.port.JournalistRepository;

import java.util.List;
import java.util.UUID;

public class InteractionReadApplicationService implements ListInteractionsUseCase {

    private final InteractionReadRepository interactionReadRepository;
    private final JournalistRepository journalistRepository;

    public InteractionReadApplicationService(InteractionReadRepository interactionReadRepository,
                                             JournalistRepository journalistRepository) {
        this.interactionReadRepository = interactionReadRepository;
        this.journalistRepository = journalistRepository;
    }

    @Override
    public List<InteractionView> listByJournalist(UUID journalistId) {
        if (!journalistRepository.existsById(journalistId)) {
            throw new JournalistNotFoundException(journalistId);
        }
        return interactionReadRepository.findByJournalistId(journalistId);
    }
}
