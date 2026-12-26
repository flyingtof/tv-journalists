package org.terrevivante.tvjournalists.infrastructure.persistence.adapter;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.terrevivante.tvjournalists.application.port.InteractionReadRepository;
import org.terrevivante.tvjournalists.application.readmodel.InteractionView;
import org.terrevivante.tvjournalists.infrastructure.persistence.springdata.SpringDataInteractionLogRepository;

import java.util.List;
import java.util.UUID;

@Component
@Transactional(readOnly = true)
public class InteractionReadRepositoryAdapter implements InteractionReadRepository {

    private final SpringDataInteractionLogRepository repo;

    public InteractionReadRepositoryAdapter(SpringDataInteractionLogRepository repo) {
        this.repo = repo;
    }

    @Override
    public List<InteractionView> findByJournalistId(UUID journalistId) {
        return repo.findViewsByJournalistId(journalistId);
    }
}
