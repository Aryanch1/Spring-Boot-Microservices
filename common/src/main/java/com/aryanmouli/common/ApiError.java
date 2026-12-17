package com.aryanmouli.common;
import java.time.Instant;
/** The one error shape every service returns, so clients parse errors once. */
public record ApiError(Instant timestamp, int status, String error, String message, String path, String requestId) {
    public static ApiError of(int status, String error, String message, String path, String requestId) {
        return new ApiError(Instant.now(), status, error, message, path, requestId);
    }
}
