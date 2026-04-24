package com.pathguide.command;

import com.pathguide.landmark.config.LandmarkListDisplaySettings;
import com.pathguide.landmark.model.Landmark;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;

public final class LandmarkListEntryRenderer {

    private final LandmarkListDisplaySettings settings;
    private final Messages messages;
    private final Function<UUID, String> ownerNameResolver;
    private final MiniMessage miniMessage;

    public LandmarkListEntryRenderer(
        LandmarkListDisplaySettings settings,
        Messages messages,
        Function<UUID, String> ownerNameResolver
    ) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.ownerNameResolver = Objects.requireNonNull(ownerNameResolver, "ownerNameResolver");
        this.miniMessage = MiniMessage.miniMessage();
    }

    public Component render(Landmark landmark, String localizedVisibility, boolean clickable) {
        Objects.requireNonNull(landmark, "landmark");
        Objects.requireNonNull(localizedVisibility, "localizedVisibility");

        Component component = deserialize(apply(messages.entryTemplate(), Map.of(
            "name", landmark.originalName(),
            "visibility", localizedVisibility,
            "world", landmark.worldName()
        )));

        if (settings.hoverDetailsEnabled()) {
            component = component.hoverEvent(HoverEvent.showText(buildHover(landmark, localizedVisibility, clickable)));
        }

        if (settings.clickableListEnabled() && clickable) {
            component = component.clickEvent(ClickEvent.runCommand("/path _listfind " + landmark.requireId()));
        }

        return component;
    }

    private Component buildHover(Landmark landmark, String localizedVisibility, boolean clickable) {
        List<Component> lines = new ArrayList<>();
        lines.add(deserialize(apply(messages.hoverHeader(), Map.of("name", landmark.originalName()))));

        if (settings.hoverShowOwner()) {
            lines.add(deserialize(apply(messages.hoverOwner(), Map.of(
                "owner", resolveOwnerName(landmark.ownerUuid())
            ))));
        }

        lines.add(deserialize(apply(messages.hoverVisibility(), Map.of("visibility", localizedVisibility))));
        lines.add(deserialize(apply(messages.hoverWorld(), Map.of("world", landmark.worldName()))));
        if (landmark.description() != null) {
            lines.add(deserialize(apply(messages.hoverDescription(), Map.of(
                "label", messages.hoverDescriptionLabel(),
                "description", landmark.description()
            ))));
        }

        if (settings.hoverShowCoordinates()) {
            lines.add(deserialize(apply(messages.hoverCoordinates(), Map.of(
                "x", Integer.toString((int) Math.floor(landmark.x())),
                "y", Integer.toString((int) Math.floor(landmark.y())),
                "z", Integer.toString((int) Math.floor(landmark.z()))
            ))));
        }

        if (settings.clickableListEnabled() && clickable) {
            lines.add(deserialize(messages.hoverClickHint()));
        }

        Component hover = Component.empty();
        for (int index = 0; index < lines.size(); index++) {
            if (index > 0) {
                hover = hover.append(Component.newline());
            }
            hover = hover.append(lines.get(index));
        }
        return hover;
    }

    private String resolveOwnerName(UUID ownerUuid) {
        String ownerName = ownerNameResolver.apply(ownerUuid);
        if (ownerName == null || ownerName.isBlank()) {
            return ownerUuid.toString();
        }
        return ownerName;
    }

    private String apply(String template, Map<String, String> placeholders) {
        String resolved = template;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            resolved = resolved.replace("{" + entry.getKey() + "}", miniMessage.escapeTags(Objects.requireNonNullElse(entry.getValue(), "")));
        }
        return resolved;
    }

    private Component deserialize(String value) {
        return miniMessage.deserialize(value);
    }
    public record Messages(
        String entryTemplate,
        String hoverHeader,
        String hoverOwner,
        String hoverVisibility,
        String hoverWorld,
        String hoverDescription,
        String hoverDescriptionLabel,
        String hoverCoordinates,
        String hoverClickHint
    ) {
        public Messages {
            Objects.requireNonNull(entryTemplate, "entryTemplate");
            Objects.requireNonNull(hoverHeader, "hoverHeader");
            Objects.requireNonNull(hoverOwner, "hoverOwner");
            Objects.requireNonNull(hoverVisibility, "hoverVisibility");
            Objects.requireNonNull(hoverWorld, "hoverWorld");
            Objects.requireNonNull(hoverDescription, "hoverDescription");
            Objects.requireNonNull(hoverDescriptionLabel, "hoverDescriptionLabel");
            Objects.requireNonNull(hoverCoordinates, "hoverCoordinates");
            Objects.requireNonNull(hoverClickHint, "hoverClickHint");
        }
    }
}
