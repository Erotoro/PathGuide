package com.pathguide.command;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.data.repository.DatabaseLandmarkRepository;
import com.pathguide.bootstrap.PathGuidePlugin;
import com.pathguide.landmark.config.LandmarkFeatures;
import com.pathguide.landmark.config.LandmarkListDisplaySettings;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import com.pathguide.landmark.service.LandmarkRules;
import com.pathguide.landmark.service.LandmarkService;
import com.pathguide.landmark.service.LandmarkValidationService;
import com.pathguide.landmark.service.WordFilterService;
import com.pathguide.landmark.service.WordFilterSettings;
import com.pathguide.lang.LocalizationService;
import com.pathguide.lang.LocalizationSettings;
import com.pathguide.navigation.config.NavigationConfig;
import com.pathguide.navigation.format.DirectionFormatter;
import com.pathguide.navigation.format.DistanceFormatter;
import com.pathguide.navigation.service.ActionBarService;
import com.pathguide.navigation.service.DeathLocationService;
import com.pathguide.navigation.service.LandmarkLookupService;
import com.pathguide.navigation.service.NavigationService;
import com.pathguide.navigation.session.NavigationSessionManager;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

class PathCommandPermissionAndEdgeCasesTest {

    @Test
    void permission_pathCreate_withPermission_commandExecutes() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.create", "pathguide.create.private");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"create", "home"});

        assertThat(handled).isTrue();
        assertThat(harness.repository.listOwnerLandmarks(player.id)).hasSize(1);
    }

    @Test
    void permission_pathCreate_withoutPermission_commandBlocked() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"create", "home"});

        assertThat(handled).isTrue();
        assertThat(harness.repository.listOwnerLandmarks(player.id)).isEmpty();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    @Test
    void permission_pathRemove_withoutPermission_commandBlocked() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"remove", "home"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    @Test
    void permission_pathRename_withoutPermission_commandBlocked() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"rename", "home", "base"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    @Test
    void permission_pathPrivacy_withoutPermission_commandBlocked() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"privacy", "home", "public"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    @Test
    void permission_pathShare_withoutPermission_commandBlocked() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"share", "home", "Other"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    @Test
    void permission_pathGoto_withoutPermission_commandBlocked() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"goto", "10", "10"});

        assertThat(handled).isTrue();
        assertThat(harness.navigationService.hasActiveSession(player.id)).isFalse();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    @Test
    void permission_pathFind_withPermission_commandExecutes() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.find");
        Landmark landmark = harness.repository.create(sampleLandmark(player.id, "home", LandmarkVisibility.PUBLIC, 0));

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"find", landmark.originalName()});

        assertThat(handled).isTrue();
        assertThat(harness.navigationService.hasActiveSession(player.id)).isTrue();
    }

    @Test
    void permission_pathList_withPermission_commandExecutes() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.list");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"list"});

        assertThat(handled).isTrue();
    }

    @Test
    void permission_pathInfo_withPermission_commandExecutes() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.info");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"info", "missing"});

        assertThat(handled).isTrue();
    }

    @Test
    void pathList_emptyResult_sendsEmptyMessage() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.list");

        harness.command.onCommand(player.proxy, null, "path", new String[] {"list"});

        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("no landmarks"));
    }

    @Test
    void pathList_pageZero_handledWithoutCrash() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.list");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"list", "0"});

        assertThat(handled).isTrue();
    }

    @Test
    void pathList_pageExceedsMax_handledWithoutCrash() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.list", "pathguide.create", "pathguide.create.private");
        harness.command.onCommand(player.proxy, null, "path", new String[] {"create", "home"});

        boolean handled;
        try (BukkitServerScope ignored = new BukkitServerScope(server((method, args) -> {
            if (method.getName().equals("getOfflinePlayer") && args != null && args.length == 1 && args[0] instanceof UUID) {
                return offlinePlayer((UUID) args[0], "Owner");
            }
            return defaultValue(method.getReturnType());
        }))) {
            handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"list", "999"});
        }

        assertThat(handled).isTrue();
    }

    @Test
    void pathList_nonNumericPage_handledWithoutCrash() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.list");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"list", "abc"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("page"));
    }

    @Test
    void pathStop_noActiveSession_sendsMessage_doesNotThrow() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.find");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"stop"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("no active"));
    }

    @Test
    void pathGoto_nanInput_rejectedWithError() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.goto");

        harness.command.onCommand(player.proxy, null, "path", new String[] {"goto", "NaN", "10"});

        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("invalid coordinates"));
        assertThat(harness.navigationService.hasActiveSession(player.id)).isFalse();
    }

    @Test
    void pathGoto_infinityInput_rejectedWithError() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.goto");

        harness.command.onCommand(player.proxy, null, "path", new String[] {"goto", "Infinity", "10"});

        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("invalid coordinates"));
        assertThat(harness.navigationService.hasActiveSession(player.id)).isFalse();
    }

    @Test
    void pathGoto_exceedsWorldLimit_rejectedWithError() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.goto");

        harness.command.onCommand(player.proxy, null, "path", new String[] {"goto", "30000001", "0"});

        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("invalid coordinates"));
        assertThat(harness.navigationService.hasActiveSession(player.id)).isFalse();
    }

    @Test
    void pathDeath_noDeathRecorded_sendsError_doesNotThrow() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.death");

        boolean handled = harness.command.onCommand(player.proxy, null, "path", new String[] {"death"});

        assertThat(handled).isTrue();
        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("no death location"));
    }

    @Test
    void pathShare_senderIsTarget_rejectedWithError() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.share");
        harness.repository.create(sampleLandmark(player.id, "home", LandmarkVisibility.PUBLIC, 2));

        try (BukkitServerScope ignored = new BukkitServerScope(server((method, args) -> {
            if (method.getName().equals("getPlayerExact") && args != null && "Self".equals(args[0])) {
                return player.proxy;
            }
            return defaultValue(method.getReturnType());
        }))) {
            harness.command.onCommand(player.proxy, null, "path", new String[] {"share", "home", "Self"});
        }

        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("cannot") || m.toLowerCase().contains("error"));
    }

    @Test
    void pathInfo_nonExistentLandmark_sendsError() {
        Harness harness = harness();
        PlayerState player = playerWithPerms("pathguide.use", "pathguide.info");

        harness.command.onCommand(player.proxy, null, "path", new String[] {"info", "missing"});

        assertThat(player.messagesAsText()).anyMatch(m -> m.toLowerCase().contains("no landmark found"));
    }

    private static Harness harness() {
        InMemoryRepository repository = new InMemoryRepository();
        LocalizationService localizationService = testLocalizationService();
        LandmarkRules rules = new LandmarkRules(3, 32, 2, 16, "^[a-zA-Z0-9 _\\-']+$", LandmarkVisibility.PRIVATE, LandmarkVisibility.PUBLIC, 10, "[Landmark]");
        LandmarkService landmarkService = new LandmarkService(
            repository,
            new LandmarkValidationService(
                new LandmarkNameNormalizer(),
                new WordFilterService(WordFilterSettings.disabled()),
                repository,
                rules
            )
        );
        NavigationService navigationService = new NavigationService(
            repository,
            new LandmarkLookupService(repository),
            new LandmarkNameNormalizer(),
            localizationService,
            new NavigationSessionManager(),
            new NavigationConfig(20L, 6.0D, true, false),
            new DirectionFormatter(),
            new DistanceFormatter(),
            new ActionBarService(),
            new DeathLocationService()
        );
        PathCommand command = new PathCommand(
            landmarkService,
            navigationService,
            localizationService,
            new LandmarkNameNormalizer(),
            new DeathLocationService(),
            rules,
            new LandmarkFeatures(true, true),
            new LandmarkListDisplaySettings(true, true, true, true)
        );
        return new Harness(command, navigationService, repository);
    }

    private static PlayerState playerWithPerms(String... perms) {
        PlayerState state = new PlayerState();
        state.permissions.addAll(Set.of(perms));
        state.proxy = playerProxy(state);
        return state;
    }

    private static Player playerProxy(PlayerState state) {
        InvocationHandler handler = (proxy, method, args) -> {
            return switch (method.getName()) {
                case "hasPermission" -> state.permissions.contains((String) args[0]);
                case "getUniqueId" -> state.id;
                case "getName" -> state.name;
                case "getWorld" -> state.world;
                case "getLocation" -> state.location.clone();
                case "setCompassTarget" -> null;
                case "sendMessage" -> {
                    if (args != null && args.length > 0) {
                        if (args[0] instanceof Component component) {
                            state.messages.add(PlainTextComponentSerializer.plainText().serialize(component));
                        } else {
                            state.messages.add(String.valueOf(args[0]));
                        }
                    }
                    yield null;
                }
                case "sendActionBar" -> null;
                case "isOnline" -> true;
                default -> defaultValue(method.getReturnType());
            };
        };
        return (Player) Proxy.newProxyInstance(PathCommandPermissionAndEdgeCasesTest.class.getClassLoader(), new Class<?>[] {Player.class}, handler);
    }

    private static World world(String name) {
        return (World) Proxy.newProxyInstance(
            PathCommandPermissionAndEdgeCasesTest.class.getClassLoader(),
            new Class<?>[] {World.class},
            (proxy, method, args) -> method.getName().equals("getName") ? name : defaultValue(method.getReturnType())
        );
    }

    private static Landmark sampleLandmark(UUID ownerUuid, String name, LandmarkVisibility visibility, int offset) {
        Instant now = Instant.now();
        return Landmark.newLandmark(
            ownerUuid,
            "world",
            100.0D + offset,
            64.0D,
            200.0D + offset,
            name,
            name,
            visibility,
            "world",
            100 + offset,
            64,
            200 + offset,
            now,
            now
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

    private static Server server(ServerMethodRouter router) {
        return (Server) Proxy.newProxyInstance(
            PathCommandPermissionAndEdgeCasesTest.class.getClassLoader(),
            new Class<?>[] {Server.class},
            (proxy, method, args) -> router.route(method, args)
        );
    }

    private static OfflinePlayer offlinePlayer(UUID id, String name) {
        return (OfflinePlayer) Proxy.newProxyInstance(
            PathCommandPermissionAndEdgeCasesTest.class.getClassLoader(),
            new Class<?>[] {OfflinePlayer.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getUniqueId" -> id;
                case "getName" -> name;
                default -> defaultValue(method.getReturnType());
            }
        );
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
            } catch (Exception exception) {
                throw new RuntimeException(exception);
            }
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

    private static final class Harness {
        private final PathCommand command;
        private final NavigationService navigationService;
        private final InMemoryRepository repository;

        private Harness(PathCommand command, NavigationService navigationService, InMemoryRepository repository) {
            this.command = command;
            this.navigationService = navigationService;
            this.repository = repository;
        }
    }

    private static final class PlayerState {
        private final UUID id = UUID.randomUUID();
        private final String name = "Tester";
        private final World world = world("world");
        private final Location location = new Location(world, 0.0D, 64.0D, 0.0D);
        private final Set<String> permissions = new HashSet<>();
        private final List<String> messages = new ArrayList<>();
        private Player proxy;

        private List<String> messagesAsText() {
            return messages;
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

        @Override
        public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) {
            Landmark current = findById(landmarkId).orElseThrow();
            Landmark updated = new Landmark(current.id(), current.ownerUuid(), current.worldName(), current.x(), current.y(), current.z(), newOriginalName, newNormalizedName, current.visibility(), current.markerWorld(), current.markerX(), current.markerY(), current.markerZ(), current.createdAt(), updatedAt, current.description());
            landmarks.removeIf(l -> l.requireId() == landmarkId);
            landmarks.add(updated);
            return updated;
        }

        @Override
        public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) {
            Landmark current = findById(landmarkId).orElseThrow();
            Landmark updated = new Landmark(current.id(), current.ownerUuid(), current.worldName(), current.x(), current.y(), current.z(), current.originalName(), current.normalizedName(), visibility, current.markerWorld(), current.markerX(), current.markerY(), current.markerZ(), current.createdAt(), updatedAt, current.description());
            landmarks.removeIf(l -> l.requireId() == landmarkId);
            landmarks.add(updated);
            return updated;
        }

        @Override public Optional<Landmark> findById(long landmarkId) { return landmarks.stream().filter(l -> l.requireId() == landmarkId).findFirst(); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName)).findFirst(); }
        @Override public List<Landmark> listPublicLandmarks() { return landmarks.stream().filter(l -> l.visibility() == LandmarkVisibility.PUBLIC).toList(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return landmarks.stream().filter(l -> l.ownerUuid().equals(ownerUuid)).toList(); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return landmarks.stream().filter(l -> l.markerWorld().equals(worldName) && l.markerX() == x && l.markerY() == y && l.markerZ() == z).findFirst(); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) { return landmarks.stream().anyMatch(l -> l.visibility() == LandmarkVisibility.PUBLIC && l.normalizedName().equals(normalizedName) && (excludedLandmarkId == null || l.requireId() != excludedLandmarkId)); }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) { return landmarks.stream().anyMatch(l -> l.visibility() == LandmarkVisibility.PRIVATE && l.ownerUuid().equals(ownerUuid) && l.normalizedName().equals(normalizedName) && (excludedLandmarkId == null || l.requireId() != excludedLandmarkId)); }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return landmarks.stream().filter(l -> l.normalizedName().equals(normalizedName)).toList(); }
    }
}
