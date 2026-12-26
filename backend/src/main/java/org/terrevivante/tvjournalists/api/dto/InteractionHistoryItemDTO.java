package org.terrevivante.tvjournalists.api.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record InteractionHistoryItemDTO(
        UUID id,
        LocalDate date,
        String description,
        UUID activityId,
        String createdBy,
        OffsetDateTime createdAt
) {}
