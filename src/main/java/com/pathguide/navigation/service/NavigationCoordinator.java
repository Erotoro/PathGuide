package com.pathguide.navigation.service;

import com.pathguide.navigation.session.NavigationSession;
import com.pathguide.scheduler.ScheduledTaskHandle;
import com.pathguide.scheduler.TaskScheduler;
import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class NavigationCoordinator implements AutoCloseable {

    private final NavigationService navigationService;
    private final TaskScheduler taskScheduler;
    private final long updateIntervalTicks;
    private ScheduledTaskHandle taskHandle;

    public NavigationCoordinator(
        NavigationService navigationService,
        TaskScheduler taskScheduler,
        long updateIntervalTicks
    ) {
        this.navigationService = Objects.requireNonNull(navigationService, "navigationService");
        this.taskScheduler = Objects.requireNonNull(taskScheduler, "taskScheduler");
        this.updateIntervalTicks = updateIntervalTicks;
    }

    public void start() {
        if (taskHandle != null) {
            return;
        }

        taskHandle = taskScheduler.runRepeating(updateIntervalTicks, updateIntervalTicks, this::tick);
    }

    private void tick() {
        for (NavigationSession session : navigationService.getSessionManagerSnapshot()) {
            Player player = Bukkit.getPlayer(session.playerId());
            if (player == null || !player.isOnline()) {
                navigationService.stopNavigation(session.playerId());
                continue;
            }

            taskScheduler.executePlayer(player, () -> navigationService.updateActiveNavigation(player));
        }
    }

    @Override
    public void close() {
        if (taskHandle != null) {
            taskHandle.cancel();
            taskHandle = null;
        }
    }
}
