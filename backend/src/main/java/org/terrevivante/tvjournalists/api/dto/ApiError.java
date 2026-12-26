package org.terrevivante.tvjournalists.api.dto;

/**
 * @param code stable identifier clients can rely on to recognise the error, or {@code null}
 */
public record ApiError(int status, String message, String code) {

    public ApiError(int status, String message) {
        this(status, message, null);
    }
}
