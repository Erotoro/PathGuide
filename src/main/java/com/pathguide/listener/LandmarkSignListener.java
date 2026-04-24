package com.pathguide.listener;

import com.pathguide.landmark.service.LandmarkMutationResult;
import com.pathguide.landmark.service.LandmarkMutationStatus;
import com.pathguide.landmark.service.LandmarkRules;
import com.pathguide.landmark.service.LandmarkService;
import com.pathguide.landmark.service.LandmarkValidationStatus;
import com.pathguide.landmark.config.LandmarkFeatures;
import com.pathguide.lang.LocalizationService;
import java.util.Map;
import java.util.Objects;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.SignChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public final class LandmarkSignListener implements Listener {

    private static final PlainTextComponentSerializer PLAIN_TEXT = PlainTextComponentSerializer.plainText();

    private final LandmarkService landmarkService;
    private final LocalizationService localizationService;
    private final LandmarkRules rules;
    private final LandmarkFeatures features;

    public LandmarkSignListener(
        LandmarkService landmarkService,
        LocalizationService localizationService,
        LandmarkRules rules,
        LandmarkFeatures features
    ) {
        this.landmarkService = Objects.requireNonNull(landmarkService, "landmarkService");
        this.localizationService = Objects.requireNonNull(localizationService, "localizationService");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.features = Objects.requireNonNull(features, "features");
    }

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        if (!features.signRegistrationEnabled()) {
            return;
        }

        String header = getSignLine(event, 0);
        String rawName = getSignLine(event, 1);
        if (header.isEmpty() || rawName.isEmpty()) {
            return;
        }

        if (!rules.signHeader().equalsIgnoreCase(header)) {
            return;
        }

        Player player = event.getPlayer();
        if (rules.signDefaultVisibility() == com.pathguide.landmark.model.LandmarkVisibility.PRIVATE && !features.privateLandmarksEnabled()) {
            localizationService.send(player, "landmark.private-disabled");
            event.setCancelled(true);
            return;
        }
        if (!player.hasPermission("pathguide.create") || !player.hasPermission("pathguide.create." + rules.signDefaultVisibility().name().toLowerCase())) {
            localizationService.send(player, "command.common.no-permission");
            event.setCancelled(true);
            return;
        }

        LandmarkMutationResult result = landmarkService.createPlayerLandmark(
            player.getUniqueId(),
            event.getBlock().getWorld().getName(),
            event.getBlock().getX(),
            event.getBlock().getY(),
            event.getBlock().getZ(),
            rawName,
            rules.signDefaultVisibility()
        );
        if (result.status() == LandmarkMutationStatus.CREATED) {
            event.line(0, Component.text(rules.signHeader()));
            event.line(1, Component.text(result.landmark().orElseThrow().originalName()));
            localizationService.send(player, "sign.create-success", Map.of(
                "name", result.landmark().orElseThrow().originalName()
            ));
            return;
        }
        if (result.status() == LandmarkMutationStatus.MARKER_OCCUPIED) {
            localizationService.send(player, "landmark.marker-occupied");
            event.setCancelled(true);
            return;
        }

        if (result.validation().isPresent()) {
            LandmarkValidationStatus status = result.validation().orElseThrow().status();
            localizationService.send(player, status.messageKey(), Map.of(
                "min", Integer.toString(rules.minLength()),
                "max", Integer.toString(rules.maxLength()),
                "maxWords", Integer.toString(rules.maxWords()),
                "maxWordLength", Integer.toString(rules.maxWordLength()),
                "term", result.validation().orElseThrow().matchedTerm().orElse("")
            ));
        }
        event.setCancelled(true);
    }

    private String getSignLine(SignChangeEvent event, int index) {
        if (event.lines().size() <= index) {
            return "";
        }
        Component line = event.line(index);
        if (line == null) {
            return "";
        }
        String plain = PLAIN_TEXT.serialize(line);
        return plain == null ? "" : plain.trim();
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (!features.signRegistrationEnabled()) {
            return;
        }

        Block block = event.getBlock();
        if (!(block.getState() instanceof Sign)) {
            return;
        }

        LandmarkMutationResult result = landmarkService.removeByMarker(
            block.getWorld().getName(),
            block.getX(),
            block.getY(),
            block.getZ()
        );
        if (result.status() == LandmarkMutationStatus.REMOVED && result.landmark().isPresent()) {
            localizationService.send(event.getPlayer(), "sign.remove-success", Map.of(
                "name", result.landmark().orElseThrow().originalName()
            ));
        }
    }
}
