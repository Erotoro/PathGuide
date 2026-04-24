package com.pathguide.command;

import java.util.Arrays;

final class PathCommandArguments {

    private PathCommandArguments() {
    }

    static String joinRange(String[] args, int fromInclusive, int toExclusive) {
        if (fromInclusive < 0 || toExclusive < fromInclusive || toExclusive > args.length) {
            throw new IllegalArgumentException("Invalid argument range.");
        }
        return String.join(" ", Arrays.copyOfRange(args, fromInclusive, toExclusive));
    }
}
