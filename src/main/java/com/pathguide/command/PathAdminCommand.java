package com.pathguide.command;

import com.pathguide.bootstrap.ReloadService;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.name.LandmarkNameNormalizer;
import com.pathguide.landmark.service.LandmarkMutationResult;
import com.pathguide.landmark.service.LandmarkMutationStatus;
import com.pathguide.landmark.service.LandmarkService;
import com.pathguide.lang.LocalizationService;
import com.pathguide.update.UpdateService;
import com.pathguide.update.UpdateCheckResult;
import com.pathguide.update.UpdateStatus;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public final class PathAdminCommand implements CommandExecutor, TabCompleter {

    private final ReloadService reloadService;
    private final UpdateService updateService;
    private final LandmarkService landmarkService;
    private final LocalizationService localizationService;
    private final LandmarkNameNormalizer nameNormalizer;

    public PathAdminCommand(
        ReloadService reloadService,
        UpdateService updateService,
        LandmarkService landmarkService,
        LocalizationService localizationService,
        LandmarkNameNormalizer nameNormalizer
    ) {
        this.reloadService = Objects.requireNonNull(reloadService, "reloadService");
        this.updateService = Objects.requireNonNull(updateService, "updateService");
        this.landmarkService = Objects.requireNonNull(landmarkService, "landmarkService");
        this.localizationService = Objects.requireNonNull(localizationService, "localizationService");
        this.nameNormalizer = Objects.requireNonNull(nameNormalizer, "nameNormalizer");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            localizationService.send(sender, "command.pathadmin.usage");
            return true;
        }

        return switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "updates" -> handleUpdates(sender);
            case "remove" -> handleRemove(sender, args);
            case "inspect" -> handleInspect(sender, args);
            default -> {
                localizationService.send(sender, "command.pathadmin.usage");
                yield true;
            }
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("pathguide.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            List<String> subcommands = new java.util.ArrayList<>(List.of("reload", "remove", "inspect"));
            if (sender.hasPermission("pathguide.admin.update")) {
                subcommands.add("updates");
            }
            return subcommands.stream()
                .filter(value -> value.startsWith(args[0].toLowerCase()))
                .toList();
        }
        return List.of();
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("pathguide.admin")) {
            localizationService.send(sender, "command.common.no-permission");
            return true;
        }
        sender.sendMessage(reloadService.reload());
        return true;
    }

    private boolean handleUpdates(CommandSender sender) {
        if (!sender.hasPermission("pathguide.admin.update")) {
            localizationService.send(sender, "command.common.no-permission");
            return true;
        }

        UpdateStatus status = updateService.status();
        UpdateCheckResult result = updateService.getCachedResult();
        switch (status) {
            case DISABLED -> localizationService.send(sender, "command.pathadmin.updates-disabled");
            case NOT_CONFIGURED -> localizationService.send(sender, "command.pathadmin.updates-not-configured");
            case CHECKING -> localizationService.send(sender, "command.pathadmin.updates-checking");
            case FAILED -> localizationService.send(sender, "command.pathadmin.updates-failed", Map.of(
                "error", result.errorMessage().orElse("unknown")
            ));
            case UP_TO_DATE -> localizationService.send(sender, "command.pathadmin.updates-up-to-date-detail", Map.of(
                "current", result.currentVersion(),
                "latest", result.latestVersion().orElse(result.currentVersion())
            ));
            case UPDATE_AVAILABLE -> localizationService.send(sender, "command.pathadmin.updates-available-detail", Map.of(
                "current", result.currentVersion(),
                "latest", result.latestVersion().orElse("?"),
                "url", result.releaseUrl().orElse(localizationService.get("update.no-link"))
            ));
        }
        return true;
    }

    private boolean handleRemove(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pathguide.admin")) {
            localizationService.send(sender, "command.common.no-permission");
            return true;
        }
        if (args.length < 2) {
            localizationService.send(sender, "command.pathadmin.remove-usage");
            return true;
        }

        String normalizedName = nameNormalizer.normalizeForLookup(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
        List<Landmark> matches = landmarkService.inspect(normalizedName);
        if (matches.size() > 1) {
            localizationService.send(sender, "command.pathadmin.remove-ambiguous");
            return true;
        }

        LandmarkMutationResult result = landmarkService.removeAdmin(normalizedName);
        if (result.status() == LandmarkMutationStatus.NOT_FOUND) {
            localizationService.send(sender, "landmark.not-found-generic");
        } else {
            localizationService.send(sender, "command.pathadmin.remove-success", Map.of(
                "name", result.landmark().orElseThrow().originalName()
            ));
        }
        return true;
    }

    private boolean handleInspect(CommandSender sender, String[] args) {
        if (!sender.hasPermission("pathguide.admin")) {
            localizationService.send(sender, "command.common.no-permission");
            return true;
        }
        if (args.length < 2) {
            localizationService.send(sender, "command.pathadmin.inspect-usage");
            return true;
        }

        String normalizedName = nameNormalizer.normalizeForLookup(String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length)));
        List<Landmark> matches = landmarkService.inspect(normalizedName);
        if (matches.isEmpty()) {
            localizationService.send(sender, "landmark.not-found-generic");
            return true;
        }

        localizationService.send(sender, "command.pathadmin.inspect-header", Map.of("name", normalizedName));
        for (Landmark match : matches) {
            localizationService.send(sender, "command.pathadmin.inspect-entry", Map.of(
                "name", match.originalName(),
                "visibility", match.visibility().name().toLowerCase(),
                "owner", match.ownerUuid().toString(),
                "world", match.worldName()
            ));
        }
        return true;
    }
}
