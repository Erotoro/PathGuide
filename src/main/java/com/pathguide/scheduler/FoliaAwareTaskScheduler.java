package com.pathguide.scheduler;

import java.lang.reflect.Method;
import java.util.Objects;
import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

public final class FoliaAwareTaskScheduler implements TaskScheduler {

    private final Plugin plugin;
    private final FoliaBindings foliaBindings;

    public FoliaAwareTaskScheduler(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.foliaBindings = detectFoliaBindings();
    }

    @Override
    public ScheduledTaskHandle runRepeating(long initialDelayTicks, long periodTicks, Runnable task) {
        if (foliaBindings == null) {
            BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin, task, initialDelayTicks, periodTicks);
            return bukkitTask::cancel;
        }

        try {
            Object globalRegionScheduler = ReflectiveAccess.invoke(foliaBindings.serverGetGlobalRegionScheduler(), Bukkit.getServer());
            Object scheduledTask = ReflectiveAccess.invoke(
                foliaBindings.globalSchedulerRunAtFixedRate(),
                globalRegionScheduler,
                plugin,
                (Consumer<Object>) ignored -> task.run(),
                initialDelayTicks,
                periodTicks
            );

            return () -> ReflectiveAccess.invoke(foliaBindings.scheduledTaskCancel(), scheduledTask);
        } catch (IllegalStateException exception) {
            throw new IllegalStateException("Unable to schedule global repeating task.", exception);
        }
    }

    @Override
    public void executePlayer(Player player, Runnable task) {
        if (foliaBindings == null) {
            Bukkit.getScheduler().runTask(plugin, task);
            return;
        }

        try {
            Object scheduler = ReflectiveAccess.invoke(foliaBindings.playerGetScheduler(), player);
            ReflectiveAccess.invoke(
                foliaBindings.entitySchedulerRun(),
                scheduler,
                plugin,
                (Consumer<Object>) ignored -> task.run(),
                (Runnable) () -> {
                }
            );
        } catch (IllegalStateException exception) {
            throw new IllegalStateException("Unable to schedule player task.", exception);
        }
    }

    private FoliaBindings detectFoliaBindings() {
        try {
            Class<?> globalSchedulerType = Class.forName("io.papermc.paper.threadedregions.scheduler.GlobalRegionScheduler");
            Class<?> entitySchedulerType = Class.forName("io.papermc.paper.threadedregions.scheduler.EntityScheduler");
            Class<?> scheduledTaskType = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");

            return new FoliaBindings(
                ReflectiveAccess.publicMethod(Bukkit.getServer().getClass(), "getGlobalRegionScheduler"),
                ReflectiveAccess.publicMethod(Player.class, "getScheduler"),
                ReflectiveAccess.publicMethod(globalSchedulerType, "runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class),
                ReflectiveAccess.publicMethod(entitySchedulerType, "run", Plugin.class, Consumer.class, Runnable.class),
                ReflectiveAccess.publicMethod(scheduledTaskType, "cancel")
            );
        } catch (ClassNotFoundException | IllegalStateException exception) {
            return null;
        }
    }

    private record FoliaBindings(
        Method serverGetGlobalRegionScheduler,
        Method playerGetScheduler,
        Method globalSchedulerRunAtFixedRate,
        Method entitySchedulerRun,
        Method scheduledTaskCancel
    ) {
    }
}
