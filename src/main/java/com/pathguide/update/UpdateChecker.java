package com.pathguide.update;

public interface UpdateChecker {
    UpdateReleaseInfo fetchLatestRelease() throws Exception;
}
