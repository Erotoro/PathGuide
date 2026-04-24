package com.pathguide.navigation.model;

public enum NavigationStopReason {
    MANUAL("navigation.stopped.manual"),
    ARRIVED("navigation.stopped.arrived"),
    LANDMARK_REMOVED("navigation.stopped.removed"),
    TARGET_IN_ANOTHER_WORLD("navigation.stopped.other-world"),
    PLAYER_QUIT(null);

    private final String messageKey;

    NavigationStopReason(String messageKey) {
        this.messageKey = messageKey;
    }

    public String messageKey() {
        return messageKey;
    }
}
