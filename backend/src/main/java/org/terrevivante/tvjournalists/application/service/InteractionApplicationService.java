package org.terrevivante.tvjournalists.application.service;

import org.terrevivante.tvjournalists.application.command.LogInteractionCommand;
import org.terrevivante.tvjournalists.application.exception.ActivityNotFoundException;
import org.terrevivante.tvjournalists.application.exception.ActivityNotOwnedByJournalistException;
import org.terrevivante.tvjournalists.application.exception.JournalistNotFoundException;
import org.terrevivante.tvjournalists.application.validation.ApplicationValidator;
import org.terrevivante.tvjournalists.application.usecase.LogInteractionUseCase;
import org.terrevivante.tvjournalists.domain.model.InteractionLog;
import org.terrevivante.tvjournalists.domain.port.ActivityRepository;
import org.terrevivante.tvjournalists.domain.port.InteractionLogRepository;
import org.terrevivante.tvjournalists.domain.port.JournalistRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

public class InteractionApplicationService implements LogInteractionUseCase {

    private final InteractionLogRepository interactionLogRepository;
    private final JournalistRepository journalistRepository;
    private final ActivityRepository activityRepository;
    private final ApplicationValidator applicationValidator;

    public InteractionApplicationService(InteractionLogRepository interactionLogRepository,
                                         JournalistRepository journalistRepository,
                                         ActivityRepository activityRepository,
                                         ApplicationValidator applicationValidator) {
        this.interactionLogRepository = interactionLogRepository;
        this.journalistRepository = journalistRepository;
        this.activityRepository = activityRepository;
        this.applicationValidator = applicationValidator;
    }

    @Override
    public InteractionLog log(LogInteractionCommand command) {
        applicationValidator.validate(command);
        if (!journalistRepository.existsById(command.journalistId())) {
            throw new JournalistNotFoundException(command.journalistId());
        }

        if (command.activityId() != null) {
            UUID ownerId = activityRepository.findJournalistIdById(command.activityId())
                .orElseThrow(() -> new ActivityNotFoundException(command.activityId()));
            if (!command.journalistId().equals(ownerId)) {
                throw new ActivityNotOwnedByJournalistException(command.activityId(), command.journalistId());
            }
        }

        InteractionLog log = new InteractionLog(
            null,
            command.journalistId(),
            command.activityId(),
            command.date(),
            command.description(),
            command.createdBy(),
            OffsetDateTime.now()
        );
        return interactionLogRepository.save(log);
    }
}
