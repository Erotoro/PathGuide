package com.pathguide.update;

import java.util.Objects;

public record UpdateSettings(
    boolean enabled,
    boolean notifyOnJoin,
    UpdateSource source,
    String githubOwner,
    String githubRepository,
    int checkIntervalMinutes,
    int requestTimeoutSeconds
) {

    // Developer-managed update configuration.
    // Keep this out of config.yml so server admins cannot alter update source or endpoints.
    private static final boolean DEFAULT_ENABLED = true;
    private static final boolean DEFAULT_NOTIFY_ON_JOIN = true;
    private static final UpdateSource DEFAULT_SOURCE = UpdateSource.GITHUB_RELEASES;
    private static final String DEFAULT_GITHUB_OWNER = "Erotoro";
    private static final String DEFAULT_GITHUB_REPOSITORY = "PathGuide";
    private static final int DEFAULT_CHECK_INTERVAL_MINUTES = 60;
    private static final int DEFAULT_REQUEST_TIMEOUT_SECONDS = 10;

    public UpdateSettings {
        source = Objects.requireNonNullElse(source, DEFAULT_SOURCE);
        Objects.requireNonNull(source, "source");
        githubOwner = Objects.requireNonNullElse(githubOwner, "");
        githubRepository = Objects.requireNonNullElse(githubRepository, "");
        checkIntervalMinutes = Math.max(5, checkIntervalMinutes);
        requestTimeoutSeconds = Math.max(3, requestTimeoutSeconds);
    }

    public static UpdateSettings defaults() {
        return new UpdateSettings(
            DEFAULT_ENABLED,
            DEFAULT_NOTIFY_ON_JOIN,
            DEFAULT_SOURCE,
            DEFAULT_GITHUB_OWNER,
            DEFAULT_GITHUB_REPOSITORY,
            DEFAULT_CHECK_INTERVAL_MINUTES,
            DEFAULT_REQUEST_TIMEOUT_SECONDS
        );
    }

    public boolean isConfigured() {
        return enabled && !githubOwner.isBlank() && !githubRepository.isBlank();
    }
}
