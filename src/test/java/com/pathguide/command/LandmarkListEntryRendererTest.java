package com.pathguide.command;

import static org.assertj.core.api.Assertions.assertThat;

import com.pathguide.landmark.config.LandmarkListDisplaySettings;
import com.pathguide.landmark.model.Landmark;
import com.pathguide.landmark.model.LandmarkVisibility;
import java.time.Instant;
import java.util.OptionalLong;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

class LandmarkListEntryRendererTest {

    private static final PlainTextComponentSerializer PLAIN_TEXT = PlainTextComponentSerializer.plainText();

    @Test
    void renderAddsClickAndHoverDetailsWhenEnabled() {
        LandmarkListEntryRenderer renderer = new LandmarkListEntryRenderer(
            new LandmarkListDisplaySettings(true, true, true, true),
            new LandmarkListEntryRenderer.Messages(
                "• {name} [{visibility}] in {world}",
                "Landmark {name}",
                "Owner: {owner}",
                "Visibility: {visibility}",
                "World: {world}",
                "{label}: {description}",
                "Description",
                "Coordinates: {x}, {y}, {z}",
                "Click to navigate"
            ),
            uuid -> "Erotoro"
        );

        Landmark landmark = landmark("Market", LandmarkVisibility.PRIVATE);
        Component component = renderer.render(landmark, "private", true);

        assertThat(PLAIN_TEXT.serialize(component)).isEqualTo("• Market [private] in world");
        assertThat(component.clickEvent()).isEqualTo(ClickEvent.runCommand("/path _listfind 1"));

        HoverEvent<?> hoverEvent = component.hoverEvent();
        assertThat(hoverEvent).isNotNull();
        assertThat(hoverEvent.action()).isEqualTo(HoverEvent.Action.SHOW_TEXT);
        assertThat(PLAIN_TEXT.serialize((Component) hoverEvent.value()))
            .contains("Landmark Market")
            .contains("Owner: Erotoro")
            .contains("Visibility: private")
            .contains("World: world")
            .contains("Coordinates: 10, 64, 12")
            .contains("Click to navigate");
    }

    @Test
    void renderOmitsCoordinatesWhenConfiguredOff() {
        LandmarkListEntryRenderer renderer = new LandmarkListEntryRenderer(
            new LandmarkListDisplaySettings(true, true, false, true),
            new LandmarkListEntryRenderer.Messages(
                "• {name} [{visibility}] in {world}",
                "Landmark {name}",
                "Owner: {owner}",
                "Visibility: {visibility}",
                "World: {world}",
                "{label}: {description}",
                "Description",
                "Coordinates: {x}, {y}, {z}",
                "Click to navigate"
            ),
            uuid -> "Erotoro"
        );

        Component component = renderer.render(landmark("Market", LandmarkVisibility.PUBLIC), "public", true);

        assertThat(component.hoverEvent()).isNotNull();
        assertThat(PLAIN_TEXT.serialize((Component) component.hoverEvent().value()))
            .doesNotContain("Coordinates:")
            .contains("Owner: Erotoro");
    }

    @Test
    void renderIncludesDescriptionInHoverWhenPresent() {
        LandmarkListEntryRenderer renderer = new LandmarkListEntryRenderer(
            new LandmarkListDisplaySettings(true, true, true, true),
            new LandmarkListEntryRenderer.Messages(
                "• {name} [{visibility}] in {world}",
                "Landmark {name}",
                "Owner: {owner}",
                "Visibility: {visibility}",
                "World: {world}",
                "{label}: {description}",
                "Description",
                "Coordinates: {x}, {y}, {z}",
                "Click to navigate"
            ),
            uuid -> "Erotoro"
        );

        Component component = renderer.render(landmarkWithDescription("Market", LandmarkVisibility.PUBLIC, "Village center"), "public", true);

        assertThat(component.hoverEvent()).isNotNull();
        assertThat(PLAIN_TEXT.serialize((Component) component.hoverEvent().value()))
            .contains("Description: Village center");
    }

    @Test
    void renderFallsBackToPlainEntryWhenInteractivityDisabled() {
        LandmarkListEntryRenderer renderer = new LandmarkListEntryRenderer(
            new LandmarkListDisplaySettings(false, false, false, false),
            new LandmarkListEntryRenderer.Messages(
                "• {name} [{visibility}] in {world}",
                "Landmark {name}",
                "Owner: {owner}",
                "Visibility: {visibility}",
                "World: {world}",
                "{label}: {description}",
                "Description",
                "Coordinates: {x}, {y}, {z}",
                "Click to navigate"
            ),
            UUID::toString
        );

        Component component = renderer.render(landmark("Market", LandmarkVisibility.PUBLIC), "public", false);

        assertThat(PLAIN_TEXT.serialize(component)).isEqualTo("• Market [public] in world");
        assertThat(component.clickEvent()).isNull();
        assertThat(component.hoverEvent()).isNull();
    }

    private Landmark landmark(String name, LandmarkVisibility visibility) {
        Instant now = Instant.parse("2026-04-19T20:00:00Z");
        return new Landmark(
            OptionalLong.of(1L),
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "world",
            10.5D,
            64.0D,
            12.5D,
            name,
            name.toLowerCase(),
            visibility,
            "world",
            10,
            64,
            12,
            now,
            now
        );
    }

    private Landmark landmarkWithDescription(String name, LandmarkVisibility visibility, String description) {
        Instant now = Instant.parse("2026-04-19T20:00:00Z");
        return new Landmark(
            OptionalLong.of(1L),
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "world",
            10.5D,
            64.0D,
            12.5D,
            name,
            name.toLowerCase(),
            visibility,
            "world",
            10,
            64,
            12,
            now,
            now,
            description
        );
    }
}
