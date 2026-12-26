package org.terrevivante.tvjournalists.application.readmodel;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * @param createdBy username of the author, or {@code null} when it was not recorded
 */
public record InteractionView(
    UUID id,
    LocalDate date,
    String description,
    UUID activityId,
    String createdBy,
    OffsetDateTime createdAt
) {}
