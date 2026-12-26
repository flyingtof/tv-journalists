package org.terrevivante.tvjournalists.api.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.terrevivante.tvjournalists.api.dto.InteractionCreateDTO;
import org.terrevivante.tvjournalists.api.dto.InteractionDTO;
import org.terrevivante.tvjournalists.api.dto.InteractionHistoryItemDTO;
import org.terrevivante.tvjournalists.api.dto.JournalistActivityUpsertDTO;
import org.terrevivante.tvjournalists.api.dto.JournalistCreateDTO;
import org.terrevivante.tvjournalists.api.dto.JournalistListItemDTO;
import org.terrevivante.tvjournalists.api.dto.JournalistProfileActivityDTO;
import org.terrevivante.tvjournalists.api.dto.JournalistProfileDTO;
import org.terrevivante.tvjournalists.api.dto.ThemeDTO;
import org.terrevivante.tvjournalists.application.command.CreateJournalistCommand;
import org.terrevivante.tvjournalists.application.command.JournalistActivityUpsertCommand;
import org.terrevivante.tvjournalists.application.command.LogInteractionCommand;
import org.terrevivante.tvjournalists.application.command.UpdateJournalistCommand;
import org.terrevivante.tvjournalists.application.readmodel.ActivityView;
import org.terrevivante.tvjournalists.application.readmodel.InteractionView;
import org.terrevivante.tvjournalists.application.readmodel.JournalistListItemView;
import org.terrevivante.tvjournalists.application.readmodel.JournalistProfileView;
import org.terrevivante.tvjournalists.application.readmodel.ThemeView;
import org.terrevivante.tvjournalists.domain.model.Activity;
import org.terrevivante.tvjournalists.domain.model.InteractionLog;
import org.terrevivante.tvjournalists.domain.model.Journalist;
import org.terrevivante.tvjournalists.domain.model.Theme;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface JournalistMapper {

    JournalistProfileDTO toProfileDto(Journalist journalist);

    JournalistListItemDTO toListItemDto(JournalistListItemView journalist);

    JournalistProfileDTO toProfileDto(JournalistProfileView journalist);

    @Mapping(source = "media.name", target = "mediaName")
    @Mapping(source = "themes", target = "themes", qualifiedByName = "themesToOrderedSet")
    JournalistProfileActivityDTO toProfileActivityDto(Activity activity);

    @Mapping(source = "media.name", target = "mediaName")
    @Mapping(source = "themes", target = "themes", qualifiedByName = "themeViewsToOrderedSet")
    JournalistProfileActivityDTO toProfileActivityDto(ActivityView activity);


    InteractionDTO toDto(InteractionLog log);

    InteractionHistoryItemDTO toHistoryItemDto(InteractionView interaction);

    CreateJournalistCommand toCommand(JournalistCreateDTO dto);

    JournalistActivityUpsertCommand toActivityCommand(JournalistActivityUpsertDTO dto);

    default UpdateJournalistCommand toCommand(UUID id, JournalistCreateDTO dto) {
        if (dto == null) {
            return null;
        }
        return mapToUpdateJournalistCommand(id, dto);
    }

    @Mapping(target = "id", source = "id")
    @Mapping(target = "activities", source = "dto.activities")
    UpdateJournalistCommand mapToUpdateJournalistCommand(UUID id, JournalistCreateDTO dto);

    /** Null-guards {@code dto} before delegating to the generated multi-source method. */
    default LogInteractionCommand toCommand(UUID journalistId, InteractionCreateDTO dto, UUID createdBy) {
        if (dto == null) return null;
        return mapToLogInteractionCommand(journalistId, dto, createdBy);
    }

    @Mapping(source = "journalistId", target = "journalistId")
    @Mapping(source = "dto.activityId", target = "activityId")
    @Mapping(source = "dto.date", target = "date")
    @Mapping(source = "dto.description", target = "description")
    @Mapping(source = "createdBy", target = "createdBy")
    LogInteractionCommand mapToLogInteractionCommand(UUID journalistId, InteractionCreateDTO dto, UUID createdBy);

    @Named("themesToOrderedSet")
    default Set<ThemeDTO> themesToOrderedSet(List<Theme> themes) {
        if (themes == null) return Collections.emptySet();
        return themes.stream()
            .map(this::toThemeDto)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Named("themeViewsToOrderedSet")
    default Set<ThemeDTO> themeViewsToOrderedSet(List<ThemeView> themes) {
        if (themes == null) return Collections.emptySet();
        return themes.stream()
            .map(this::toThemeDto)
            .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    ThemeDTO toThemeDto(Theme theme);

    ThemeDTO toThemeDto(ThemeView theme);

}
