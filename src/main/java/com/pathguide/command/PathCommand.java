package com.pathguide.command;

import com.pathguide.landmark.config.LandmarkListDisplaySettings;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import com.pathguide.landmark.config.LandmarkFeatures;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import com.pathguide.landmark.service.LandmarkMutationResult;
import com.pathguide.landmark.service.LandmarkMutationStatus;
import com.pathguide.landmark.service.LandmarkPage;
import com.pathguide.landmark.service.LandmarkRules;
import com.pathguide.landmark.service.LandmarkService;
import com.pathguide.landmark.service.LandmarkValidationResult;
import com.pathguide.landmark.service.LandmarkValidationStatus;
import com.pathguide.lang.LocalizationService;
import com.pathguide.navigation.model.NavigationStopReason;
import com.pathguide.navigation.service.DeathLocationService;
import com.pathguide.navigation.service.NavigationService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

public final class PathCommand implements CommandExecutor, TabCompleter {
    private static final double WORLD_LIMIT = 30_000_000.0D;

    private final LandmarkService landmarkService;
    private final NavigationService navigationService;
    private final LocalizationService localizationService;
    private final LandmarkNameNormalizer nameNormalizer;
    private final LandmarkRules rules;
    private final LandmarkFeatures features;
    private final DeathLocationService deathLocationService;
    private final LandmarkListDisplaySettings listDisplaySettings;

    public PathCommand(
        LandmarkService landmarkService,
        NavigationService navigationService,
        LocalizationService localizationService,
        LandmarkNameNormalizer nameNormalizer,
        DeathLocationService deathLocationService,
        LandmarkRules rules,
        LandmarkFeatures features,
        LandmarkListDisplaySettings listDisplaySettings
    ) {
        this.landmarkService = Objects.requireNonNull(landmarkService, "landmarkService");
        this.navigationService = Objects.requireNonNull(navigationService, "navigationService");
        this.localizationService = Objects.requireNonNull(localizationService, "localizationService");
        this.nameNormalizer = Objects.requireNonNull(nameNormalizer, "nameNormalizer");
        this.deathLocationService = Objects.requireNonNull(deathLocationService, "deathLocationService");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.features = Objects.requireNonNull(features, "features");
        this.listDisplaySettings = Objects.requireNonNull(listDisplaySettings, "listDisplaySettings");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            localizationService.send(sender, "command.common.players-only");
            return true;
        }

        if (!hasPermission(player, "pathguide.use")) {
            return true;
        }

        if (args.length == 0) {
            sendUsage(player);
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "_listfind" -> handleListFind(player, args);
            case "find" -> handleFind(player, args);
            case "goto" -> handleGoto(player, args);
            case "death" -> handleDeath(player);
            case "stop" -> handleStop(player);
            case "list" -> handleList(player, args);
            case "create" -> handleCreate(player, args);
            case "remove" -> handleRemove(player, args);
            case "rename" -> handleRename(player, args);
            case "privacy" -> handlePrivacy(player, args);
            case "info" -> handleInfo(player, args);
            case "share" -> handleShare(player, args);
            default -> {
                sendUsage(player);
                yield true;
            }
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }

        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            suggestions.add("find");
            suggestions.add("list");
            suggestions.add("info");
            if (player.hasPermission("pathguide.find")) {
                suggestions.add("stop");
            }
            if (player.hasPermission("pathguide.goto")) {
                suggestions.add("goto");
            }
            if (player.hasPermission("pathguide.death")) {
                suggestions.add("death");
            }
            if (player.hasPermission("pathguide.create")) {
                suggestions.add("create");
            }
            if (player.hasPermission("pathguide.remove.own")) {
                suggestions.add("remove");
            }
            if (player.hasPermission("pathguide.rename.own")) {
                suggestions.add("rename");
            }
            if (player.hasPermission("pathguide.privacy.own")) {
                suggestions.add("privacy");
            }
            if (player.hasPermission("pathguide.share")) {
                suggestions.add("share");
            }
            return filterPrefix(suggestions, args[0]);
        }

        String subcommand = args[0].toLowerCase();
        if (subcommand.equals("find") || subcommand.equals("info")) {
            if (!player.hasPermission("pathguide.find") && !player.hasPermission("pathguide.info")) {
                return List.of();
            }
            if (subcommand.equals("find") && !player.hasPermission("pathguide.find")) {
                return List.of();
            }
            if (subcommand.equals("info") && !player.hasPermission("pathguide.info")) {
                return List.of();
            }
            return args.length == 2 ? filterPrefix(landmarkService.accessibleNames(player.getUniqueId()), args[1]) : List.of();
        }
        if (subcommand.equals("goto")) {
            if (!player.hasPermission("pathguide.goto")) {
                return List.of();
            }
            if (args.length == 2) {
                return List.of(Integer.toString(player.getLocation().getBlockX()));
            }
            if (args.length == 3) {
                return List.of(Integer.toString(player.getLocation().getBlockZ()));
            }
        }
        if (subcommand.equals("remove")) {
            if (!player.hasPermission("pathguide.remove.own")) {
                return List.of();
            }
            return args.length == 2 ? filterPrefix(landmarkService.ownNames(player.getUniqueId()), args[1]) : List.of();
        }
        if (subcommand.equals("rename")) {
            if (!player.hasPermission("pathguide.rename.own")) {
                return List.of();
            }
            return args.length == 2 ? filterPrefix(landmarkService.ownNames(player.getUniqueId()), args[1]) : List.of();
        }
        if (subcommand.equals("privacy")) {
            if (!player.hasPermission("pathguide.privacy.own")) {
                return List.of();
            }
            if (args.length == 2) {
                return filterPrefix(landmarkService.ownNames(player.getUniqueId()), args[1]);
            }
            if (args.length == 3) {
                return filterPrefix(List.of("public", "private"), args[2]);
            }
        }
        if (subcommand.equals("share")) {
            if (!player.hasPermission("pathguide.share")) {
                return List.of();
            }
            if (args.length == 2) {
                return filterPrefix(landmarkService.accessibleNames(player.getUniqueId()), args[1]);
            }
            if (args.length == 3) {
                return filterPrefix(Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .toList(), args[2]);
            }
        }
        return List.of();
    }

    private boolean handleFind(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.find")) {
            return true;
        }
        if (args.length < 2) {
            localizationService.send(player, "command.path.find-usage");
            return true;
        }
        navigationService.startNavigation(player, joinArgs(args, 1));
        return true;
    }

    private boolean handleGoto(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.goto")) {
            return true;
        }
        if (args.length != 3) {
            localizationService.send(player, "path-goto-invalid-coords");
            return true;
        }

        double x;
        double z;
        try {
            x = Double.parseDouble(args[1]);
            z = Double.parseDouble(args[2]);
        } catch (NumberFormatException exception) {
            localizationService.send(player, "path-goto-invalid-coords");
            return true;
        }

        if (Double.isNaN(x) || Double.isNaN(z) || Double.isInfinite(x) || Double.isInfinite(z)) {
            localizationService.send(player, "path-goto-invalid-coords");
            return true;
        }
        if (Math.abs(x) > WORLD_LIMIT || Math.abs(z) > WORLD_LIMIT) {
            localizationService.send(player, "path-goto-invalid-coords");
            return true;
        }

        String displayName = "(" + (int) Math.floor(x) + ", " + (int) Math.floor(z) + ")";
        navigationService.startNavigationToCoordinates(player, x, z, displayName);
        return true;
    }

    private boolean handleDeath(Player player) {
        if (!hasPermission(player, "pathguide.death")) {
            return true;
        }

        Optional<Location> deathLocation = deathLocationService.get(player.getUniqueId());
        if (deathLocation.isEmpty()) {
            localizationService.send(player, "path-death-no-location");
            return true;
        }

        Location target = deathLocation.get();
        if (target.getWorld() == null) {
            localizationService.send(player, "path-death-no-location");
            return true;
        }
        String displayName = localizationService.get(player, "path-death-display-name");
        navigationService.startNavigationToDeath(
            player,
            target.getWorld().getName(),
            target.getX(),
            target.getY(),
            target.getZ(),
            displayName
        );
        return true;
    }

    private boolean handleListFind(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.find")) {
            return true;
        }
        if (args.length != 2) {
            localizationService.send(player, "command.path.find-usage");
            return true;
        }

        long landmarkId;
        try {
            landmarkId = Long.parseLong(args[1]);
        } catch (NumberFormatException exception) {
            localizationService.send(player, "landmark.not-found-generic");
            return true;
        }

        Optional<Landmark> landmark = landmarkService.findAccessibleById(player.getUniqueId(), landmarkId);
        if (landmark.isEmpty()) {
            localizationService.send(player, "landmark.not-found-generic");
            return true;
        }

        navigationService.startNavigation(player, landmark.get());
        return true;
    }

    private boolean handleStop(Player player) {
        if (!hasPermission(player, "pathguide.find")) {
            return true;
        }
        navigationService.stopNavigation(player, NavigationStopReason.MANUAL, true);
        return true;
    }

    private boolean handleList(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.list")) {
            return true;
        }

        int page = 1;
        if (args.length >= 2) {
            try {
                page = Integer.parseInt(args[1]);
            } catch (NumberFormatException exception) {
                localizationService.send(player, "command.path.list-invalid-page");
                return true;
            }
        }

        LandmarkPage landmarkPage = landmarkService.listAccessible(player.getUniqueId(), page);
        if (landmarkPage.entries().isEmpty()) {
            localizationService.send(player, "list.empty");
            return true;
        }

        localizationService.send(player, "command.path.list-header", Map.of(
            "page", Integer.toString(landmarkPage.page()),
            "pages", Integer.toString(landmarkPage.totalPages()),
            "count", Integer.toString(landmarkPage.totalEntries())
        ));
        LandmarkListEntryRenderer renderer = createListEntryRenderer(player);
        boolean canNavigate = player.hasPermission("pathguide.find");
        for (Landmark landmark : landmarkPage.entries()) {
            player.sendMessage(renderer.render(
                landmark,
                localizationService.get(player, "landmark.visibility." + landmark.visibility().name().toLowerCase()),
                canNavigate
            ));
        }
        return true;
    }

    private boolean handleCreate(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.create")) {
            return true;
        }
        if (args.length < 2) {
            localizationService.send(player, "command.path.create-usage");
            return true;
        }

        LandmarkVisibility visibility = rules.commandDefaultVisibility();
        if (visibility == LandmarkVisibility.PRIVATE && !features.privateLandmarksEnabled()) {
            localizationService.send(player, "landmark.private-disabled");
            return true;
        }
        if (!hasCreateVisibilityPermission(player, visibility)) {
            return true;
        }

        String description = null;
        if (args.length > 2) {
            String candidateDescription = PathCommandArguments.joinRange(args, 2, args.length).trim();
            if (candidateDescription.length() > 100) {
                localizationService.send(player, "landmark-description-too-long");
                return true;
            }
            if (!candidateDescription.isEmpty()) {
                description = candidateDescription;
            }
        }

        LandmarkMutationResult result = landmarkService.createPlayerLandmark(
            player.getUniqueId(),
            player.getWorld().getName(),
            player.getLocation().getBlockX(),
            player.getLocation().getBlockY(),
            player.getLocation().getBlockZ(),
            args[1],
            visibility,
            description
        );
        sendMutationMessage(player, result, "command.path.create-success");
        return true;
    }

    private boolean handleRemove(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.remove.own")) {
            return true;
        }
        if (args.length < 2) {
            localizationService.send(player, "command.path.remove-usage");
            return true;
        }

        LandmarkMutationResult result = landmarkService.removeOwn(
            player.getUniqueId(),
            nameNormalizer.normalizeForLookup(joinArgs(args, 1))
        );
        sendMutationMessage(player, result, "command.path.remove-success");
        return true;
    }

    private boolean handleRename(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.rename.own")) {
            return true;
        }
        if (args.length < 3) {
            localizationService.send(player, "command.path.rename-usage");
            return true;
        }

        LandmarkMutationResult result = landmarkService.renameOwn(
            player.getUniqueId(),
            nameNormalizer.normalizeForLookup(args[1]),
            PathCommandArguments.joinRange(args, 2, args.length)
        );
        sendMutationMessage(player, result, "command.path.rename-success");
        return true;
    }

    private boolean handlePrivacy(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.privacy.own")) {
            return true;
        }
        if (args.length < 3) {
            localizationService.send(player, "command.path.privacy-usage");
            return true;
        }

        String visibilityArgument = args[args.length - 1];
        LandmarkVisibility targetVisibility;
        if (visibilityArgument.equalsIgnoreCase("public")) {
            targetVisibility = LandmarkVisibility.PUBLIC;
        } else if (visibilityArgument.equalsIgnoreCase("private")) {
            targetVisibility = LandmarkVisibility.PRIVATE;
        } else {
            localizationService.send(player, "command.path.privacy-usage");
            return true;
        }

        if (!hasCreateVisibilityPermission(player, targetVisibility)) {
            return true;
        }
        if (targetVisibility == LandmarkVisibility.PRIVATE && !features.privateLandmarksEnabled()) {
            localizationService.send(player, "landmark.private-disabled");
            return true;
        }

        LandmarkMutationResult result = landmarkService.updatePrivacyOwn(
            player.getUniqueId(),
            nameNormalizer.normalizeForLookup(PathCommandArguments.joinRange(args, 1, args.length - 1)),
            targetVisibility
        );
        sendMutationMessage(player, result, "command.path.privacy-success");
        return true;
    }

    private boolean handleInfo(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.info")) {
            return true;
        }
        if (args.length < 2) {
            localizationService.send(player, "command.path.info-usage");
            return true;
        }

        Optional<Landmark> landmark = landmarkService.findAccessible(
            player.getUniqueId(),
            nameNormalizer.normalizeForLookup(PathCommandArguments.joinRange(args, 1, args.length))
        );
        if (landmark.isEmpty()) {
            localizationService.send(player, "landmark.not-found", Map.of(
                "name", PathCommandArguments.joinRange(args, 1, args.length)
            ));
            return true;
        }

        Landmark result = landmark.get();
        localizationService.send(player, "command.path.info-header", Map.of("name", result.originalName()));
        localizationService.send(player, "command.path.info-line", Map.of(
            "label", localizationService.get(player, "command.path.info-label.visibility"),
            "value", localizationService.get(player, "landmark.visibility." + result.visibility().name().toLowerCase())
        ));
        localizationService.send(player, "command.path.info-line", Map.of(
            "label", localizationService.get(player, "command.path.info-label.world"),
            "value", result.worldName()
        ));
        localizationService.send(player, "command.path.info-line", Map.of(
            "label", localizationService.get(player, "command.path.info-label.x"),
            "value", Integer.toString((int) Math.floor(result.x()))
        ));
        localizationService.send(player, "command.path.info-line", Map.of(
            "label", localizationService.get(player, "command.path.info-label.y"),
            "value", Integer.toString((int) Math.floor(result.y()))
        ));
        localizationService.send(player, "command.path.info-line", Map.of(
            "label", localizationService.get(player, "command.path.info-label.z"),
            "value", Integer.toString((int) Math.floor(result.z()))
        ));
        if (result.description() != null) {
            localizationService.send(player, "command.path.info-line", Map.of(
                "label", localizationService.get(player, "landmark-info-description"),
                "value", result.description()
            ));
        }
        return true;
    }

    private boolean handleShare(Player player, String[] args) {
        if (!hasPermission(player, "pathguide.share")) {
            return true;
        }
        if (args.length < 3) {
            localizationService.send(player, "command.path.usage");
            return true;
        }

        String rawTargetName = args[args.length - 1];
        String rawLandmarkName = PathCommandArguments.joinRange(args, 1, args.length - 1);
        String normalizedName = nameNormalizer.normalizeForLookup(rawLandmarkName);

        Player target = Bukkit.getPlayerExact(rawTargetName);
        if (target == null || !target.isOnline()) {
            localizationService.send(player, "path-share-target-offline", Map.of("player", rawTargetName));
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            localizationService.send(player, "path-share-sender-is-target");
            return true;
        }

        Optional<Landmark> accessible = landmarkService.findAccessible(player.getUniqueId(), normalizedName);
        if (accessible.isEmpty()) {
            boolean hasForeignPrivate = landmarkService.inspect(normalizedName).stream()
                .anyMatch(landmark -> landmark.visibility() == LandmarkVisibility.PRIVATE && !landmark.ownerUuid().equals(player.getUniqueId()));
            if (hasForeignPrivate) {
                localizationService.send(player, "path-share-no-permission", Map.of("name", rawLandmarkName));
                return true;
            }

            localizationService.send(player, "landmark.not-found-generic");
            return true;
        }

        Landmark landmark = accessible.get();
        Component targetMessage = localizationService.component(target, "path-share-received", Map.of(
            "sender", player.getName()
        ));
        Component clickableLandmark = Component.text(landmark.originalName(), NamedTextColor.AQUA)
            .clickEvent(ClickEvent.runCommand("/path find " + landmark.originalName()));
        target.sendMessage(targetMessage.append(Component.space()).append(clickableLandmark));

        localizationService.send(player, "path-share-sent", Map.of(
            "name", landmark.originalName(),
            "player", target.getName()
        ));
        return true;
    }

    private void sendMutationMessage(Player player, LandmarkMutationResult result, String successKey) {
        if (result.status() == LandmarkMutationStatus.VALIDATION_FAILED) {
            LandmarkValidationResult validation = result.validation().orElseThrow();
            localizationService.send(player, validationKey(validation.status()), Map.of(
                "term", validation.matchedTerm().orElse(""),
                "min", Integer.toString(rules.minLength()),
                "max", Integer.toString(rules.maxLength()),
                "maxWords", Integer.toString(rules.maxWords()),
                "maxWordLength", Integer.toString(rules.maxWordLength())
            ));
            return;
        }

        if (result.status() == LandmarkMutationStatus.NOT_FOUND) {
            localizationService.send(player, "landmark.not-found-generic");
            return;
        }
        if (result.status() == LandmarkMutationStatus.MARKER_OCCUPIED) {
            localizationService.send(player, "landmark.marker-occupied");
            return;
        }

        Landmark landmark = result.landmark().orElse(null);
        if (landmark != null) {
            localizationService.send(player, successKey, Map.of(
                "name", landmark.originalName(),
                "visibility", localizationService.get(player, "landmark.visibility." + landmark.visibility().name().toLowerCase())
            ));
        }
    }

    private boolean hasCreateVisibilityPermission(Player player, LandmarkVisibility visibility) {
        return hasPermission(player, visibility == LandmarkVisibility.PUBLIC ? "pathguide.create.public" : "pathguide.create.private");
    }

    private boolean hasPermission(Player player, String permission) {
        if (player.hasPermission(permission)) {
            return true;
        }

        localizationService.send(player, "command.common.no-permission");
        return false;
    }

    private String joinArgs(String[] args, int fromIndex) {
        return PathCommandArguments.joinRange(args, fromIndex, args.length);
    }

    private List<String> filterPrefix(List<String> values, String prefix) {
        String normalizedPrefix = prefix.toLowerCase();
        List<String> result = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase().startsWith(normalizedPrefix)) {
                result.add(value);
            }
        }
        return result;
    }

    private String validationKey(LandmarkValidationStatus status) {
        return status.messageKey();
    }

    private void sendUsage(Player player) {
        List<String> navigationCommands = new ArrayList<>();
        if (player.hasPermission("pathguide.find")) {
            navigationCommands.add("/path find [name]");
            navigationCommands.add("/path stop");
        }
        if (player.hasPermission("pathguide.goto")) {
            navigationCommands.add("/path goto [x] [z]");
        }
        if (player.hasPermission("pathguide.death")) {
            navigationCommands.add("/path death");
        }

        List<String> landmarkCommands = new ArrayList<>();
        if (player.hasPermission("pathguide.list")) {
            landmarkCommands.add("/path list [page]");
        }
        if (player.hasPermission("pathguide.info")) {
            landmarkCommands.add("/path info [name]");
        }
        if (player.hasPermission("pathguide.create")) {
            landmarkCommands.add("/path create [name] [description]");
        }
        if (player.hasPermission("pathguide.remove.own")) {
            landmarkCommands.add("/path remove [name]");
        }

        List<String> managementCommands = new ArrayList<>();
        if (player.hasPermission("pathguide.rename.own")) {
            managementCommands.add("/path rename [old] [new]");
        }
        if (player.hasPermission("pathguide.privacy.own")) {
            managementCommands.add("/path privacy [name] [public|private]");
        }
        if (player.hasPermission("pathguide.share")) {
            managementCommands.add("/path share [name] [player]");
        }

        Component message = localizationService.component(player, "command.path.usage-title", Map.of(), true);
        message = appendUsageSection(player, message, "command.path.usage-navigation", navigationCommands);
        message = appendUsageSection(player, message, "command.path.usage-landmarks", landmarkCommands);
        message = appendUsageSection(player, message, "command.path.usage-management", managementCommands);
        player.sendMessage(message);
    }

    private Component appendUsageSection(Player player, Component base, String sectionKey, List<String> commands) {
        if (commands.isEmpty()) {
            return base;
        }
        return base
            .append(Component.newline())
            .append(localizationService.component(player, sectionKey, Map.of(), false))
            .append(Component.space())
            .append(formatUsageCommands(commands));
    }

    private Component formatUsageCommands(List<String> commands) {
        Component line = Component.empty();
        for (int index = 0; index < commands.size(); index++) {
            if (index > 0) {
                line = line.append(Component.text(", ", NamedTextColor.GRAY));
            }
            line = line.append(Component.text(commands.get(index), NamedTextColor.GOLD));
        }
        return line;
    }

    private LandmarkListEntryRenderer createListEntryRenderer(Player player) {
        return new LandmarkListEntryRenderer(
            listDisplaySettings,
            new LandmarkListEntryRenderer.Messages(
                localizationService.get(player, "command.path.list-entry"),
                localizationService.get(player, "command.path.list-hover.header"),
                localizationService.get(player, "command.path.list-hover.owner"),
                localizationService.get(player, "command.path.list-hover.visibility"),
                localizationService.get(player, "command.path.list-hover.world"),
                "<gray>{label}:</gray> <white>{description}</white>",
                localizationService.get(player, "landmark-info-description"),
                localizationService.get(player, "command.path.list-hover.coordinates"),
                localizationService.get(player, "command.path.list-hover.click")
            ),
            this::resolveOwnerName
        );
    }

    private String resolveOwnerName(java.util.UUID ownerUuid) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(ownerUuid);
        if (offlinePlayer.getName() != null && !offlinePlayer.getName().isBlank()) {
            return offlinePlayer.getName();
        }
        return ownerUuid.toString();
    }
}
