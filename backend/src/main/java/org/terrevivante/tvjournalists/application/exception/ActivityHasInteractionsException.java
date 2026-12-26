package org.terrevivante.tvjournalists.application.exception;

import java.util.UUID;

public class ActivityHasInteractionsException extends RuntimeException {
    public ActivityHasInteractionsException(UUID journalistId) {
        super("Cannot remove an activity that still has interactions, journalist: " + journalistId);
    }
}
