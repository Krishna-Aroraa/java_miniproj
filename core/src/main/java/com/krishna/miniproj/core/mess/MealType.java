package com.krishna.miniproj.core.mess;

/** The three meals a mess usually serves. */
public enum MealType {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner");

    private final String label;

    MealType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
