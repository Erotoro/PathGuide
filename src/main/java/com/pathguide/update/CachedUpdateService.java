package com.pathguide.update;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class CachedUpdateService implements UpdateService {

    private final UpdateSettings settings;
    private final UpdateChecker checker;
    private final String currentVersion;
    private final PluginVersionComparator versionComparator;
    private final ScheduledExecutorService executor;
    private final AtomicReference<UpdateCheckResult> cachedResult;
    private final AtomicBoolean refreshInProgress;

    public CachedUpdateService(UpdateSettings settings, UpdateChecker checker, String currentVersion) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.checker = Objects.requireNonNull(checker, "checker");
        this.currentVersion = Objects.requireNonNull(currentVersion, "currentVersion");
        this.versionComparator = new PluginVersionComparator();
        this.executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "PathGuide-UpdateChecker");
            thread.setDaemon(true);
            return thread;
        });
        this.refreshInProgress = new AtomicBoolean(false);
        this.cachedResult = new AtomicReference<>(initialResult());
    }

    @Override
    public void start() {
        if (!settings.isConfigured()) {
            return;
        }

        requestRefresh();
        executor.scheduleWithFixedDelay(this::safeRefresh, settings.checkIntervalMinutes(), settings.checkIntervalMinutes(), TimeUnit.MINUTES);
    }

    @Override
    public void requestRefresh() {
        if (!settings.isConfigured()) {
            return;
        }

        executor.execute(this::safeRefresh);
    }

    @Override
    public UpdateCheckResult getCachedResult() {
        return cachedResult.get();
    }

    @Override
    public UpdateSettings settings() {
        return settings;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }

    private void safeRefresh() {
        if (!refreshInProgress.compareAndSet(false, true)) {
            return;
        }

        UpdateCheckResult previous = cachedResult.get();
        cachedResult.set(UpdateCheckResult.checking(currentVersion, previous));
        try {
            UpdateReleaseInfo releaseInfo = checker.fetchLatestRelease();
            UpdateStatus status = versionComparator.isNewer(releaseInfo.version(), currentVersion)
                ? UpdateStatus.UPDATE_AVAILABLE
                : UpdateStatus.UP_TO_DATE;
            cachedResult.set(UpdateCheckResult.resolved(status, currentVersion, releaseInfo.version(), releaseInfo.releaseUrl()));
        } catch (Exception exception) {
            cachedResult.set(UpdateCheckResult.failed(currentVersion, exception.getMessage(), previous));
        } finally {
            refreshInProgress.set(false);
        }
    }

    private UpdateCheckResult initialResult() {
        if (!settings.enabled()) {
            return UpdateCheckResult.disabled(currentVersion);
        }
        if (!settings.isConfigured()) {
            return UpdateCheckResult.notConfigured(currentVersion);
        }
        return UpdateCheckResult.checking(currentVersion, null);
    }
}
