package com.pathguide.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UpdateSettingsTest {

    @Test
    void usesDeveloperDefaults() {
        UpdateSettings settings = UpdateSettings.defaults();

        assertThat(settings.enabled()).isTrue();
        assertThat(settings.notifyOnJoin()).isTrue();
        assertThat(settings.source()).isEqualTo(UpdateSource.GITHUB_RELEASES);
        assertThat(settings.githubOwner()).isEqualTo("Erotoro");
        assertThat(settings.githubRepository()).isEqualTo("PathGuide");
        assertThat(settings.checkIntervalMinutes()).isEqualTo(60);
        assertThat(settings.requestTimeoutSeconds()).isEqualTo(10);
    }

    @Test
    void appliesMinimumBounds() {
        UpdateSettings settings = new UpdateSettings(
            true,
            true,
            UpdateSource.GITHUB_RELEASES,
            "owner",
            "repo",
            1,
            1
        );

        assertThat(settings.checkIntervalMinutes()).isEqualTo(5);
        assertThat(settings.requestTimeoutSeconds()).isEqualTo(3);
    }
}
