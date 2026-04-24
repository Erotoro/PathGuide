package com.pathguide.update;

import java.time.Instant;
import java.util.Optional;

public record UpdateCheckResult(
    UpdateStatus status,
    String currentVersion,
    Optional<String> latestVersion,
    Optional<String> releaseUrl,
    Optional<Instant> checkedAt,
    Optional<String> errorMessage
) {

    public static UpdateCheckResult disabled(String currentVersion) {
        return new UpdateCheckResult(UpdateStatus.DISABLED, currentVersion, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static UpdateCheckResult notConfigured(String currentVersion) {
        return new UpdateCheckResult(UpdateStatus.NOT_CONFIGURED, currentVersion, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    public static UpdateCheckResult checking(String currentVersion, UpdateCheckResult previous) {
        return new UpdateCheckResult(
            UpdateStatus.CHECKING,
            currentVersion,
            previous == null ? Optional.empty() : previous.latestVersion(),
            previous == null ? Optional.empty() : previous.releaseUrl(),
            previous == null ? Optional.empty() : previous.checkedAt(),
            Optional.empty()
        );
    }

    public static UpdateCheckResult failed(String currentVersion, String errorMessage, UpdateCheckResult previous) {
        return new UpdateCheckResult(
            UpdateStatus.FAILED,
            currentVersion,
            previous == null ? Optional.empty() : previous.latestVersion(),
            previous == null ? Optional.empty() : previous.releaseUrl(),
            Optional.of(Instant.now()),
            Optional.ofNullable(errorMessage)
        );
    }

    public static UpdateCheckResult resolved(
        UpdateStatus status,
        String currentVersion,
        String latestVersion,
        String releaseUrl
    ) {
        return new UpdateCheckResult(
            status,
            currentVersion,
            Optional.ofNullable(latestVersion),
            Optional.ofNullable(releaseUrl),
            Optional.of(Instant.now()),
            Optional.empty()
        );
    }
}
