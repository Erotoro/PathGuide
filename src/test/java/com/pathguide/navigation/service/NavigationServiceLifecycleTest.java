package com.pathguide.navigation.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import com.pathguide.bootstrap.PathGuidePlugin;
import com.pathguide.lang.LocalizationService;
import com.pathguide.lang.LocalizationSettings;
import com.pathguide.navigation.config.NavigationConfig;
import com.pathguide.navigation.format.DirectionFormatter;
import com.pathguide.navigation.format.DistanceFormatter;
import com.pathguide.navigation.session.NavigationSession;
import com.pathguide.navigation.session.NavigationSessionManager;
import com.pathguide.navigation.session.NavigationSessionSource;
import com.pathguide.scheduler.ScheduledTaskHandle;
import com.pathguide.scheduler.TaskScheduler;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

class NavigationServiceLifecycleTest {

    @Test
    void navigation_landmark_arrivalUses3DDistance() {
        InMemoryRepository repository = new InMemoryRepository();
        UUID playerId = UUID.randomUUID();
        Landmark landmark = repository.create(landmark(playerId, "alpha", LandmarkVisibility.PUBLIC, 0.0D, 70.0D, 0.0D));
        NavigationService service = service(repository);
        World world = world("world");
        PlayerState state = new PlayerState(playerId, "Tester", world, location(world, 0.0D, 64.0D, 0.0D));
        Player player = player(state);

        service.startNavigation(player, landmark);
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(playerId)).isTrue();

        state.location = location(state.world, 0.0D, 69.0D, 0.0D);
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigation_gotoTarget_arrivalUses2DDistance_ignoresY() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        PlayerState state = new PlayerState(playerId, "Tester", world, location(world, 10.0D, 200.0D, 10.0D));
        Player player = player(state);

        service.startNavigationToCoordinates(player, 10.0D, 10.0D, "(10,10)");
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigation_deathTarget_arrivalUses2DDistance_ignoresY() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        PlayerState state = new PlayerState(playerId, "Tester", world, location(world, 5.0D, 10.0D, 5.0D));
        Player player = player(state);

        service.startNavigationToDeath(player, "world", 5.0D, 120.0D, 5.0D, "Death");
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigation_playerAboveTarget_gotoStillArrivesCorrectly() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        PlayerState state = new PlayerState(playerId, "Tester", world, location(world, 100.0D, 256.0D, 100.0D));
        Player player = player(state);

        service.startNavigationToCoordinates(player, 100.0D, 100.0D, "(100,100)");
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigation_playerBelowTarget_gotoStillArrivesCorrectly() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        PlayerState state = new PlayerState(playerId, "Tester", world, location(world, -100.0D, -64.0D, -100.0D));
        Player player = player(state);

        service.startNavigationToCoordinates(player, -100.0D, -100.0D, "(-100,-100)");
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigationSession_start_sessionExists() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        Player player = player(new PlayerState(playerId, "Tester", world, location(world, 0, 64, 0)));

        service.startNavigationToCoordinates(player, 200.0D, 200.0D, "(200,200)");

        assertThat(service.hasActiveSession(playerId)).isTrue();
    }

    @Test
    void navigationSession_manualStop_sessionRemoved() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        Player player = player(new PlayerState(playerId, "Tester", world, location(world, 0, 64, 0)));
        service.startNavigationToCoordinates(player, 200.0D, 200.0D, "(200,200)");

        service.stopNavigation(player, com.pathguide.navigation.model.NavigationStopReason.MANUAL, true);

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigationSession_playerDisconnect_sessionRemoved() {
        InMemoryRepository repository = new InMemoryRepository();
        NavigationService service = service(repository);
        CapturingScheduler scheduler = new CapturingScheduler();
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        PlayerState state = new PlayerState(playerId, "Tester", world, location(world, 0, 64, 0));
        Player player = player(state);
        service.startNavigationToCoordinates(player, 200.0D, 200.0D, "(200,200)");

        try (
            NavigationCoordinator coordinator = new NavigationCoordinator(service, scheduler, 20L);
            BukkitServerScope ignored = new BukkitServerScope(server((method, args) -> {
            if (method.getName().equals("getPlayer") && args != null && args.length == 1 && args[0] instanceof UUID) {
                return null;
            }
            return defaultValue(method.getReturnType());
        }))
        ) {
            coordinator.start();
            scheduler.runTick();
        }

        assertThat(service.hasActiveSession(playerId)).isFalse();
    }

    @Test
    void navigationSession_targetDeleted_sessionRemoved() {
        InMemoryRepository repository = new InMemoryRepository();
        UUID owner = UUID.randomUUID();
        Landmark landmark = repository.create(landmark(owner, "alpha", LandmarkVisibility.PUBLIC, 300.0D, 64.0D, 300.0D));
        NavigationService service = service(repository);
        World world = world("world");
        PlayerState state = new PlayerState(owner, "Tester", world, location(world, 0.0D, 64.0D, 0.0D));
        Player player = player(state);

        service.startNavigation(player, landmark);
        repository.delete(landmark.requireId());
        service.updateActiveNavigation(player);

        assertThat(service.hasActiveSession(owner)).isFalse();
    }

    @Test
    void navigationSession_startWhileNavigating_replacesExistingSession() {
        NavigationService service = service(new InMemoryRepository());
        UUID playerId = UUID.randomUUID();
        World world = world("world");
        Player player = player(new PlayerState(playerId, "Tester", world, location(world, 0, 64, 0)));

        service.startNavigationToCoordinates(player, 100.0D, 100.0D, "first");
        service.startNavigationToCoordinates(player, 200.0D, 200.0D, "second");

        NavigationSession session = service.getSession(playerId).orElseThrow();
        assertThat(session.landmarkName()).isEqualTo("second");
        assertThat(session.source()).isEqualTo(NavigationSessionSource.GOTO);
    }

    private NavigationService service(InMemoryRepository repository) {
        LocalizationService localizationService = testLocalizationService();
        return new NavigationService(
            repository,
            new LandmarkLookupService(repository),
            new LandmarkNameNormalizer(),
            localizationService,
            new NavigationSessionManager(),
            new NavigationConfig(20L, 3.0D, true, false),
            new DirectionFormatter(),
            new DistanceFormatter(),
            new ActionBarService(),
            new DeathLocationService()
        );
    }

    private static Landmark landmark(UUID ownerUuid, String normalizedName, LandmarkVisibility visibility, double x, double y, double z) {
        Instant now = Instant.now();
        return new Landmark(
            OptionalLong.empty(),
            ownerUuid,
            "world",
            x,
            y,
            z,
            normalizedName,
            normalizedName,
            visibility,
            "world",
            (int) Math.floor(x),
            (int) Math.floor(y),
            (int) Math.floor(z),
            now,
            now
        );
    }

    private static Location location(World world, double x, double y, double z) {
        return new Location(world, x, y, z);
    }

    private static World world(String name) {
        return (World) Proxy.newProxyInstance(
            NavigationServiceLifecycleTest.class.getClassLoader(),
            new Class<?>[] {World.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getName")) {
                    return name;
                }
                return defaultValue(method.getReturnType());
            }
        );
    }

    private static Player player(PlayerState state) {
        InvocationHandler handler = (proxy, method, args) -> {
            return switch (method.getName()) {
                case "getUniqueId" -> state.playerId;
                case "getName" -> state.name;
                case "hasPermission" -> state.permissions.contains((String) args[0]);
                case "getWorld" -> state.world;
                case "getLocation" -> state.location.clone();
                case "setCompassTarget" -> null;
                case "isOnline" -> state.online;
                case "sendMessage", "sendActionBar" -> null;
                default -> defaultValue(method.getReturnType());
            };
        };

        return (Player) Proxy.newProxyInstance(
            NavigationServiceLifecycleTest.class.getClassLoader(),
            new Class<?>[] {Player.class},
            handler
        );
    }

    private static Server server(ServerMethodRouter router) {
        InvocationHandler handler = (proxy, method, args) -> router.route(method, args);
        return (Server) Proxy.newProxyInstance(
            NavigationServiceLifecycleTest.class.getClassLoader(),
            new Class<?>[] {Server.class},
            handler
        );
    }

    private static LocalizationService testLocalizationService() {
        try {
            PathGuidePlugin plugin = (PathGuidePlugin) unsafe().allocateInstance(PathGuidePlugin.class);
            LocalizationService localizationService = new LocalizationService(plugin, new LocalizationSettings("en", false));
            Field bundlesField = LocalizationService.class.getDeclaredField("bundles");
            bundlesField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, YamlConfiguration> bundles = (Map<String, YamlConfiguration>) bundlesField.get(localizationService);
            bundles.clear();
            bundles.put("en", YamlConfiguration.loadConfiguration(new java.io.File("src/main/resources/lang/en.yml")));
            bundles.put("ru", YamlConfiguration.loadConfiguration(new java.io.File("src/main/resources/lang/ru.yml")));
            bundles.put("ua", YamlConfiguration.loadConfiguration(new java.io.File("src/main/resources/lang/ua.yml")));
            return localizationService;
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private static Unsafe unsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (Exception exception) {
            throw new RuntimeException(exception);
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0.0F;
        }
        if (type == double.class) {
            return 0.0D;
        }
        if (type == char.class) {
            return '\0';
        }
        return null;
    }

    private static final class PlayerState {
        private final UUID playerId;
        private final String name;
        private final java.util.Set<String> permissions = java.util.Set.of(
            "pathguide.use", "pathguide.find", "pathguide.goto", "pathguide.death"
        );
        private final World world;
        private Location location;
        private boolean online = true;

        private PlayerState(UUID playerId, String name, World world, Location location) {
            this.playerId = playerId;
            this.name = name;
            this.world = world;
            this.location = location;
        }
    }

    private static final class InMemoryRepository implements DatabaseLandmarkRepository {
        private final List<Landmark> landmarks = new ArrayList<>();
        private long nextId = 1L;

        @Override
        public Landmark create(Landmark landmark) {
            Landmark stored = landmark.withId(nextId++);
            landmarks.add(stored);
            return stored;
        }

        @Override
        public boolean delete(long landmarkId) {
            return landmarks.removeIf(l -> l.requireId() == landmarkId);
        }

        @Override public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) { throw new UnsupportedOperationException(); }
        @Override public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) { throw new UnsupportedOperationException(); }
        @Override public Optional<Landmark> findById(long landmarkId) { return landmarks.stream().filter(l -> l.requireId() == landmarkId).findFirst(); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public List<Landmark> listPublicLandmarks() { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC).toList(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return landmarks.stream().filter(l -> l.ownerUuid().equals(ownerUuid)).toList(); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return Optional.empty(); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) { return false; }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) { return false; }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return List.of(); }
    }

    private static final class CapturingScheduler implements TaskScheduler {
        private Runnable repeatingTask;

        @Override
        public ScheduledTaskHandle runRepeating(long initialDelayTicks, long periodTicks, Runnable task) {
            this.repeatingTask = task;
            return () -> this.repeatingTask = null;
        }

        @Override
        public void executePlayer(Player player, Runnable task) {
            task.run();
        }

        void runTick() {
            if (repeatingTask != null) {
                repeatingTask.run();
            }
        }
    }

    private interface ServerMethodRouter {
        Object route(Method method, Object[] args) throws Throwable;
    }

    private static final class BukkitServerScope implements AutoCloseable {
        private final Field serverField;
        private final Object previous;

        private BukkitServerScope(Server server) {
            try {
                serverField = Bukkit.class.getDeclaredField("server");
                serverField.setAccessible(true);
                previous = serverField.get(null);
                serverField.set(null, server);
            } catch (Exception exception) {
                throw new RuntimeException(exception);
            }
        }

        @Override
        public void close() {
            try {
                serverField.set(null, previous);
            } catch (IllegalAccessException exception) {
                throw new RuntimeException(exception);
            }
        }
    }
}
