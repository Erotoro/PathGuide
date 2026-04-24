package com.pathguide.bootstrap;

import com.pathguide.command.PathAdminCommand;
import com.pathguide.command.PathCommand;
import com.pathguide.config.StorageConfig;
import com.pathguide.data.database.DatabaseType;
import com.pathguide.data.database.PathGuideDatabaseManager;
import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.data.repository.sql.SqliteLandmarkRepository;
import com.pathguide.landmark.config.LandmarkFeatures;
import com.pathguide.landmark.config.LandmarkListDisplaySettings;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import com.pathguide.landmark.service.LandmarkRules;
import com.pathguide.landmark.service.LandmarkService;
import com.pathguide.landmark.service.LandmarkValidationService;
import com.pathguide.landmark.service.WordFilterService;
import com.pathguide.landmark.service.WordFilterSettings;
import com.pathguide.lang.LocalizationService;
import com.pathguide.lang.LocalizationSettings;
import com.pathguide.listener.AdminUpdateNotificationListener;
import com.pathguide.listener.DeathLocationListener;
import com.pathguide.listener.LandmarkSignListener;
import com.pathguide.listener.NavigationPlayerListener;
import com.pathguide.metrics.MetricsService;
import com.pathguide.metrics.MetricsSettings;
import com.pathguide.navigation.config.NavigationConfig;
import com.pathguide.navigation.format.DirectionFormatter;
import com.pathguide.navigation.format.DistanceFormatter;
import com.pathguide.navigation.service.ActionBarService;
import com.pathguide.navigation.service.DeathLocationService;
import com.pathguide.navigation.service.LandmarkLookupService;
import com.pathguide.navigation.service.NavigationCoordinator;
import com.pathguide.navigation.service.NavigationService;
import com.pathguide.navigation.session.NavigationSessionManager;
import com.pathguide.scheduler.FoliaAwareTaskScheduler;
import com.pathguide.scheduler.TaskScheduler;
import com.pathguide.update.CachedUpdateService;
import com.pathguide.update.GitHubReleasesUpdateChecker;
import com.pathguide.update.UpdateService;
import com.pathguide.update.UpdateSettings;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

public final class PathGuideApplication implements AutoCloseable {

    private final PathGuideDatabaseManager databaseManager;
    private final NavigationCoordinator navigationCoordinator;
    private final UpdateService updateService;
    private final List<Listener> listeners;
    private final DeathLocationService deathLocationService;
    private final PathCommand pathCommand;
    private final PathAdminCommand pathAdminCommand;

    private boolean listenersRegistered;
    private boolean closed;

    private PathGuideApplication(
        PathGuideDatabaseManager databaseManager,
        NavigationCoordinator navigationCoordinator,
        UpdateService updateService,
        List<Listener> listeners,
        DeathLocationService deathLocationService,
        PathCommand pathCommand,
        PathAdminCommand pathAdminCommand
    ) {
        this.databaseManager = databaseManager;
        this.navigationCoordinator = navigationCoordinator;
        this.updateService = updateService;
        this.listeners = listeners;
        this.deathLocationService = deathLocationService;
        this.pathCommand = pathCommand;
        this.pathAdminCommand = pathAdminCommand;
    }

    public static PathGuideApplication bootstrap(PathGuidePlugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        Logger logger = plugin.getLogger();
        PathGuideDatabaseManager databaseManager = null;
        NavigationCoordinator navigationCoordinator = null;
        UpdateService updateService = null;
        DeathLocationService deathLocationService = null;

        try {
            PluginConfigurationLoader configurationLoader = new PluginConfigurationLoader(plugin);
            FileConfiguration configuration = configurationLoader.loadConfiguration();
            UpdateSettings updateSettings = UpdateSettings.defaults();
            StorageConfig storageConfig = resolveStorageConfig(configuration, plugin.getLogger()::warning);
            NavigationConfig navigationConfig = NavigationConfig.from(configuration);
            LocalizationSettings localizationSettings = LocalizationSettings.from(configuration);
            MetricsSettings metricsSettings = MetricsSettings.defaults();
            LandmarkRules landmarkRules = LandmarkRules.from(configuration);
            LandmarkFeatures landmarkFeatures = LandmarkFeatures.from(configuration);
            LandmarkListDisplaySettings listDisplaySettings = LandmarkListDisplaySettings.from(configuration);
            boolean updateNotificationsEnabled = configuration.getBoolean(
                "general.update-notifications-enabled",
                updateSettings.notifyOnJoin()
            );
            LandmarkNameNormalizer nameNormalizer = new LandmarkNameNormalizer();

            databaseManager = new PathGuideDatabaseManager(
                storageConfig.toDatabaseSettings(plugin.getDataFolder().toPath())
            );
            databaseManager.initialize();

            DatabaseLandmarkRepository landmarkRepository;
            if (databaseManager.settings().type() == DatabaseType.SQLITE) {
                landmarkRepository = new SqliteLandmarkRepository(databaseManager);
            } else {
                throw new UnsupportedOperationException("MySQL repository implementation is not available yet.");
            }

            LocalizationService localizationService = new LocalizationService(plugin, localizationSettings);
            localizationService.load();

            WordFilterService wordFilterService = new WordFilterService(
                WordFilterSettings.from(new File(plugin.getDataFolder(), "blocked-words.yml"))
            );
            LandmarkValidationService validationService = new LandmarkValidationService(
                nameNormalizer,
                wordFilterService,
                landmarkRepository,
                landmarkRules
            );
            LandmarkService landmarkService = new LandmarkService(landmarkRepository, validationService);
            deathLocationService = new DeathLocationService();
            NavigationService navigationService = new NavigationService(
                landmarkRepository,
                new LandmarkLookupService(landmarkRepository),
                nameNormalizer,
                localizationService,
                new NavigationSessionManager(),
                navigationConfig,
                new DirectionFormatter(),
                new DistanceFormatter(),
                new ActionBarService(),
                deathLocationService
            );

            updateService = new CachedUpdateService(
                updateSettings,
                new GitHubReleasesUpdateChecker(updateSettings),
                plugin.getPluginMeta().getVersion()
            );
            updateService.start();

            new MetricsService(
                plugin,
                metricsSettings,
                localizationSettings,
                storageConfig,
                updateSettings,
                landmarkFeatures
            );

            List<Listener> listeners = new ArrayList<>();
            listeners.add(new NavigationPlayerListener(navigationService));
            listeners.add(new DeathLocationListener(deathLocationService));
            listeners.add(new AdminUpdateNotificationListener(updateNotificationsEnabled, updateService, localizationService));
            if (landmarkFeatures.signRegistrationEnabled()) {
                listeners.add(new LandmarkSignListener(landmarkService, localizationService, landmarkRules, landmarkFeatures));
            }

            TaskScheduler taskScheduler = new FoliaAwareTaskScheduler(plugin);
            navigationCoordinator = new NavigationCoordinator(
                navigationService,
                taskScheduler,
                navigationConfig.updateIntervalTicks()
            );
            navigationCoordinator.start();

            PathCommand pathCommand = new PathCommand(
                landmarkService,
                navigationService,
                localizationService,
                nameNormalizer,
                deathLocationService,
                landmarkRules,
                landmarkFeatures,
                listDisplaySettings
            );
            PathAdminCommand pathAdminCommand = new PathAdminCommand(
                new ReloadService(plugin),
                updateService,
                landmarkService,
                localizationService,
                nameNormalizer
            );

            return new PathGuideApplication(
                databaseManager,
                navigationCoordinator,
                updateService,
                listeners,
                deathLocationService,
                pathCommand,
                pathAdminCommand
            );
        } catch (Exception ex) {
            closeQuietly(navigationCoordinator, "Failed to close navigation coordinator after bootstrap failure", logger);
            closeQuietly(updateService, "Failed to close update service after bootstrap failure", logger);
            closeQuietly(databaseManager, "Failed to close database manager after bootstrap failure", logger);
            throw ex;
        }
    }

    public synchronized void bindCommands(JavaPlugin plugin) {
        if (closed) {
            throw new IllegalStateException("Cannot bind commands for a closed application.");
        }
        registerCommand(plugin, "path", pathCommand);
        registerCommand(plugin, "pathadmin", pathAdminCommand);
    }

    public synchronized void registerListeners(JavaPlugin plugin) {
        if (closed) {
            throw new IllegalStateException("Cannot register listeners for a closed application.");
        }
        if (listenersRegistered) {
            return;
        }
        for (Listener listener : listeners) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        }
        listenersRegistered = true;
    }

    public synchronized void unregisterListeners() {
        if (!listenersRegistered) {
            return;
        }
        listeners.forEach(HandlerList::unregisterAll);
        listenersRegistered = false;
    }

    static StorageConfig resolveStorageConfig(FileConfiguration configuration, Consumer<String> warningLogger) {
        StorageConfig storageConfig = StorageConfig.from(configuration);
        if (storageConfig.type() != DatabaseType.MYSQL) {
            return storageConfig;
        }

        warningLogger.accept("MySQL storage is not yet implemented. Falling back to SQLite.");
        return new StorageConfig(
            DatabaseType.SQLITE,
            storageConfig.sqliteFileName(),
            storageConfig.host(),
            storageConfig.port(),
            storageConfig.database(),
            storageConfig.username(),
            storageConfig.password()
        );
    }

    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;

        navigationCoordinator.close();
        unregisterListeners();
        // Death locations are in-memory only and are intentionally reset on shutdown/reload.
        deathLocationService.clearAll();
        updateService.close();
        databaseManager.close();
    }

    private static void closeQuietly(AutoCloseable closeable, String message, Logger logger) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception closeException) {
            logger.log(Level.SEVERE, message, closeException);
        }
    }

    private static void registerCommand(JavaPlugin plugin, String name, Object commandHandler) {
        PluginCommand command = plugin.getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Command '" + name + "' is not defined in plugin.yml.");
        }

        command.setExecutor((org.bukkit.command.CommandExecutor) commandHandler);
        if (commandHandler instanceof org.bukkit.command.TabCompleter tabCompleter) {
            command.setTabCompleter(tabCompleter);
        }
    }
}
