package com.pathguide.navigation.format;

public final class DistanceFormatter {

    public String formatBlocks(double distance) {
        return Long.toString(Math.round(distance));
    }
}
