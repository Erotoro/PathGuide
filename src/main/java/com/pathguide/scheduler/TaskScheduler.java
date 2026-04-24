package com.pathguide.scheduler;

import org.bukkit.entity.Player;

public interface TaskScheduler {

    ScheduledTaskHandle runRepeating(long initialDelayTicks, long periodTicks, Runnable task);

    void executePlayer(Player player, Runnable task);
}
