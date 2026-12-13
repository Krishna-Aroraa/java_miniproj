package com.krishna.miniproj.core.split;

/** How a shared bill is divided between the people who took part in it. */
public enum SplitMode {
    EQUAL("Equally"),
    CUSTOM("Custom amounts");

    private final String label;

    SplitMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
