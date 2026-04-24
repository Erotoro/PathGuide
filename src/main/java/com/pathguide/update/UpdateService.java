package com.pathguide.update;

public interface UpdateService extends AutoCloseable {

    void start();

    void requestRefresh();

    UpdateCheckResult getCachedResult();

    default UpdateStatus status() {
        return getCachedResult().status();
    }

    UpdateSettings settings();

    @Override
    void close();
}
