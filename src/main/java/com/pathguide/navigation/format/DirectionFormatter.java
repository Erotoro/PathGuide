package com.pathguide.navigation.format;

public final class DirectionFormatter {

    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    public String formatArrow(float playerYaw, double deltaX, double deltaZ) {
        double absoluteBearing = Math.toDegrees(Math.atan2(-deltaX, deltaZ));
        double relative = normalizeDegrees(absoluteBearing - playerYaw);
        int index = Math.floorMod((int) Math.round(relative / 45.0D), ARROWS.length);
        return ARROWS[index];
    }

    private double normalizeDegrees(double angle) {
        double normalized = angle % 360.0D;
        if (normalized < 0.0D) {
            normalized += 360.0D;
        }
        return normalized;
    }
}
