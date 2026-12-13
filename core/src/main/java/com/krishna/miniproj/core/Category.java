package com.krishna.miniproj.core;

/** Expense buckets shown on the dashboard. */
public enum Category {
    FOOD("Food"),
    MESS("Mess"),
    TRAVEL("Travel"),
    STATIONERY("Stationery"),
    RECHARGE("Recharge"),
    RENT("Rent"),
    FUN("Fun"),
    OTHER("Other");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Category fromName(String name) {
        if (name != null) {
            for (Category category : values()) {
                if (category.name().equalsIgnoreCase(name)) {
                    return category;
                }
            }
        }
        return OTHER;
    }
}
