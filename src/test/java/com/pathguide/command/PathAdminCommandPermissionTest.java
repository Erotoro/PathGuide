package com.pathguide.command;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.bootstrap.ReloadService;
import com.pathguide.bootstrap.PathGuidePlugin;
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
import com.pathguide.update.UpdateCheckResult;
import com.pathguide.update.UpdateService;
import com.pathguide.update.UpdateSettings;
import com.pathguide.update.UpdateStatus;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

class PathAdminCommandPermissionTest {

    @Test
    void permission_pathadminReload_withoutPermission_commandBlocked() {
        SenderState sender = senderWithPerms();
        PathAdminCommand command = command();

        boolean handled = command.onCommand(sender.proxy, null, "pathadmin", new String[] {"reload"});

        assertThat(handled).isTrue();
        assertThat(sender.messages).anyMatch(m -> m.toLowerCase().contains("permission"));
    }

    private PathAdminCommand command() {
        return new PathAdminCommand(
            unsafeAllocate(ReloadService.class),
            new StubUpdateService(),
            new LandmarkService(
                new EmptyRepository(),
                new LandmarkValidationService(
                    new LandmarkNameNormalizer(),
                    new WordFilterService(WordFilterSettings.disabled()),
                    new EmptyRepository(),
                    new LandmarkRules(3, 32, 2, 16, "^[a-zA-Z0-9 _\\-']+$", LandmarkVisibility.PRIVATE, LandmarkVisibility.PUBLIC, 10, "[Landmark]")
                )
            ),
            testLocalizationService(),
            new LandmarkNameNormalizer()
        );
    }

    private SenderState senderWithPerms(String... perms) {
        SenderState state = new SenderState();
        state.permissions.addAll(Set.of(perms));
        state.proxy = (CommandSender) Proxy.newProxyInstance(
            PathAdminCommandPermissionTest.class.getClassLoader(),
            new Class<?>[] {CommandSender.class},
            (proxy, method, args) -> {
                return switch (method.getName()) {
                    case "hasPermission" -> state.permissions.contains((String) args[0]);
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
                    default -> defaultValue(method.getReturnType());
                };
            }
        );
        return state;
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

    private static <T> T unsafeAllocate(Class<T> type) {
        try {
            return type.cast(unsafe().allocateInstance(type));
        } catch (InstantiationException exception) {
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

    private static final class SenderState {
        private final Set<String> permissions = new java.util.HashSet<>();
        private final List<String> messages = new ArrayList<>();
        private CommandSender proxy;
    }

    private static final class StubUpdateService implements UpdateService {
        @Override public void start() {}
        @Override public void requestRefresh() {}
        @Override public UpdateCheckResult getCachedResult() { return UpdateCheckResult.resolved(UpdateStatus.UP_TO_DATE, "1.0.0", "1.0.0", null); }
        @Override public UpdateSettings settings() { return UpdateSettings.defaults(); }
        @Override public void close() {}
    }

    private static final class EmptyRepository implements com.pathguide.data.repository.DatabaseLandmarkRepository {
        @Override public Landmark create(Landmark landmark) { return landmark.withId(1L); }
        @Override public boolean delete(long landmarkId) { return false; }
        @Override public Landmark rename(long landmarkId, String newOriginalName, String newNormalizedName, Instant updatedAt) { throw new UnsupportedOperationException(); }
        @Override public Landmark updateVisibility(long landmarkId, LandmarkVisibility visibility, Instant updatedAt) { throw new UnsupportedOperationException(); }
        @Override public Optional<Landmark> findById(long landmarkId) { return Optional.empty(); }
        @Override public Optional<Landmark> findByExactNormalizedName(String normalizedName) { return Optional.empty(); }
        @Override public Optional<Landmark> findPublicByNormalizedName(String normalizedName) { return Optional.empty(); }
        @Override public Optional<Landmark> findPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName) { return Optional.empty(); }
        @Override public List<Landmark> listPublicLandmarks() { return List.of(); }
        @Override public List<Landmark> listOwnerLandmarks(UUID ownerUuid) { return List.of(); }
        @Override public Optional<Landmark> findByMarkerLocation(String worldName, int x, int y, int z) { return Optional.empty(); }
        @Override public boolean existsPublicByNormalizedName(String normalizedName, Long excludedLandmarkId) { return false; }
        @Override public boolean existsPrivateByOwnerAndNormalizedName(UUID ownerUuid, String normalizedName, Long excludedLandmarkId) { return false; }
        @Override public List<Landmark> inspectByNormalizedName(String normalizedName) { return List.of(); }
    }
}
