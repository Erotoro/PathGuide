package com.pathguide.update;

import com.google.gson.Gson;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;

public final class GitHubReleasesUpdateChecker implements UpdateChecker {

    private final HttpClient httpClient;
    private final UpdateSettings settings;
    private final Gson gson;

    public GitHubReleasesUpdateChecker(UpdateSettings settings) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(settings.requestTimeoutSeconds())).build(), settings, new Gson());
    }

    GitHubReleasesUpdateChecker(HttpClient httpClient, UpdateSettings settings, Gson gson) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.gson = Objects.requireNonNull(gson, "gson");
    }

    @Override
    public UpdateReleaseInfo fetchLatestRelease() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.github.com/repos/" + settings.githubOwner() + "/" + settings.githubRepository() + "/releases/latest"))
            .timeout(Duration.ofSeconds(settings.requestTimeoutSeconds()))
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "PathGuide-UpdateChecker")
            .GET()
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("GitHub API responded with status " + response.statusCode());
        }

        GitHubReleaseResponse release = gson.fromJson(response.body(), GitHubReleaseResponse.class);
        if (release == null || release.tag_name == null || release.tag_name.isBlank()) {
            throw new IllegalStateException("GitHub latest release response did not contain a tag_name.");
        }

        String releaseUrl = release.html_url;
        if (releaseUrl == null || releaseUrl.isBlank()) {
            releaseUrl = "https://github.com/" + settings.githubOwner() + "/" + settings.githubRepository() + "/releases";
        }
        return new UpdateReleaseInfo(release.tag_name, releaseUrl);
    }

    private static final class GitHubReleaseResponse {
        String tag_name;
        String html_url;
    }
}
