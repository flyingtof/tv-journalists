package org.terrevivante.tvjournalists.application.service;

import org.terrevivante.tvjournalists.application.command.CreateJournalistCommand;
import org.terrevivante.tvjournalists.application.command.JournalistActivityUpsertCommand;
import org.terrevivante.tvjournalists.application.command.UpdateJournalistCommand;
import org.terrevivante.tvjournalists.application.exception.ActivityHasInteractionsException;
import org.terrevivante.tvjournalists.application.exception.JournalistNotFoundException;
import org.terrevivante.tvjournalists.application.exception.MediaNotFoundException;
import org.terrevivante.tvjournalists.application.exception.ThemeNotFoundException;
import org.terrevivante.tvjournalists.application.validation.ApplicationValidator;
import org.terrevivante.tvjournalists.application.usecase.CreateJournalistUseCase;
import org.terrevivante.tvjournalists.application.usecase.DeleteJournalistUseCase;
import org.terrevivante.tvjournalists.application.usecase.GetJournalistUseCase;
import org.terrevivante.tvjournalists.application.usecase.SearchJournalistsUseCase;
import org.terrevivante.tvjournalists.application.usecase.UpdateJournalistUseCase;
import org.terrevivante.tvjournalists.domain.model.Activity;
import org.terrevivante.tvjournalists.domain.model.Journalist;
import org.terrevivante.tvjournalists.domain.model.Media;
import org.terrevivante.tvjournalists.domain.model.Theme;
import org.terrevivante.tvjournalists.domain.port.InteractionLogRepository;
import org.terrevivante.tvjournalists.domain.port.JournalistRepository;
import org.terrevivante.tvjournalists.domain.port.MediaRepository;
import org.terrevivante.tvjournalists.domain.port.ThemeRepository;
import org.terrevivante.tvjournalists.domain.query.JournalistSearchCriteria;
import org.terrevivante.tvjournalists.domain.query.PageRequest;
import org.terrevivante.tvjournalists.domain.query.PageResult;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

public class JournalistApplicationService
    implements CreateJournalistUseCase, UpdateJournalistUseCase, DeleteJournalistUseCase,
               GetJournalistUseCase, SearchJournalistsUseCase {

    private final JournalistRepository journalistRepository;
    private final InteractionLogRepository interactionLogRepository;
    private final MediaRepository mediaRepository;
    private final ThemeRepository themeRepository;
    private final ApplicationValidator applicationValidator;

    public JournalistApplicationService(JournalistRepository journalistRepository,
                                        InteractionLogRepository interactionLogRepository,
                                        MediaRepository mediaRepository,
                                        ThemeRepository themeRepository,
                                        ApplicationValidator applicationValidator) {
        this.journalistRepository = journalistRepository;
        this.interactionLogRepository = interactionLogRepository;
        this.mediaRepository = mediaRepository;
        this.themeRepository = themeRepository;
        this.applicationValidator = applicationValidator;
    }

    @Override
    public Journalist create(CreateJournalistCommand command) {
        applicationValidator.validate(command);
        Journalist journalist = new Journalist(
            null,
            command.firstName().trim(),
            command.lastName().trim(),
            blankToNull(command.globalEmail()),
            blankToNull(command.globalPhone()),
            null,
            null,
            resolveActivities(null, command.activities())
        );
        return journalistRepository.save(journalist);
    }

    @Override
    public Journalist update(UpdateJournalistCommand command) {
        applicationValidator.validate(command);
        Journalist existing = getById(command.id());
        ensureRemovedActivitiesHaveNoInteractions(command);
        Journalist updated = new Journalist(
            existing.id(),
            command.firstName().trim(),
            command.lastName().trim(),
            blankToNull(command.globalEmail()),
            blankToNull(command.globalPhone()),
            existing.createdAt(),
            existing.updatedAt(),
            resolveActivities(existing.id(), command.activities())
        );
        return journalistRepository.save(updated);
    }

    @Override
    public void delete(UUID id) {
        if (!journalistRepository.existsById(id)) {
            throw new JournalistNotFoundException(id);
        }
        interactionLogRepository.deleteByJournalistId(id);
        journalistRepository.deleteById(id);
    }

    @Override
    public Journalist getById(UUID id) {
        return journalistRepository.findById(id)
            .orElseThrow(() -> new JournalistNotFoundException(id));
    }

    @Override
    public PageResult<Journalist> search(JournalistSearchCriteria criteria, PageRequest pageRequest) {
        return journalistRepository.search(criteria, pageRequest);
    }

    private void ensureRemovedActivitiesHaveNoInteractions(UpdateJournalistCommand command) {
        List<UUID> keptActivityIds = command.activities().stream()
            .map(JournalistActivityUpsertCommand::id)
            .filter(Objects::nonNull)
            .toList();
        if (interactionLogRepository.existsLinkedToActivityNotIn(command.id(), keptActivityIds)) {
            throw new ActivityHasInteractionsException(command.id());
        }
    }

    private List<Activity> resolveActivities(UUID journalistId, List<JournalistActivityUpsertCommand> activities) {
        if (activities == null || activities.isEmpty()) return List.of();
        // Load every referenced media and theme in two queries, whatever the number of activities.
        Set<UUID> mediaIds = activities.stream()
            .map(JournalistActivityUpsertCommand::mediaId)
            .collect(Collectors.toSet());
        Set<UUID> themeIds = activities.stream()
            .flatMap(cmd -> cmd.themeIds().stream())
            .collect(Collectors.toSet());
        Map<UUID, Media> mediaById = mediaRepository.findAllById(mediaIds).stream()
            .collect(Collectors.toMap(Media::id, Function.identity()));
        // Report the first unknown id in request order, as the activities are checked in that order.
        activities.stream().map(JournalistActivityUpsertCommand::mediaId)
            .filter(id -> !mediaById.containsKey(id))
            .findFirst()
            .ifPresent(id -> {
                throw new MediaNotFoundException(id);
            });
        Map<UUID, Theme> themeById = themeIds.isEmpty()
            ? Map.of()
            : themeRepository.findAllById(themeIds).stream()
                .collect(Collectors.toMap(Theme::id, Function.identity()));
        activities.stream().flatMap(cmd -> cmd.themeIds().stream())
            .filter(id -> !themeById.containsKey(id))
            .findFirst()
            .ifPresent(id -> {
                throw new ThemeNotFoundException(id);
            });
        return activities.stream()
            .map(cmd -> {
                Media media = mediaById.get(cmd.mediaId());
                List<Theme> themes = cmd.themeIds().stream().map(themeById::get).toList();
                return new Activity(
                    cmd.id(),
                    journalistId,
                    media,
                    JournalistActivityUpsertCommand.DEFAULT_ROLE,
                    blankToNull(cmd.specificEmail()),
                    blankToNull(cmd.specificPhone()),
                    themes
                );
            })
            .toList();
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
