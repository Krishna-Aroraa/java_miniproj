package com.krishna.miniproj.core.mess;

import java.time.LocalDate;
import java.util.Objects;

/** One meal eaten in the mess on a given day. */
public final class MealEntry {

    private final long id;
    private final LocalDate date;
    private final MealType type;

    public MealEntry(LocalDate date, MealType type) {
        this(0L, date, type);
    }

    public MealEntry(long id, LocalDate date, MealType type) {
        if (date == null) {
            throw new IllegalArgumentException("Pick a date");
        }
        if (type == null) {
            throw new IllegalArgumentException("Pick a meal");
        }
        this.id = id;
        this.date = date;
        this.type = type;
    }

    public long id() {
        return id;
    }

    public LocalDate date() {
        return date;
    }

    public MealType type() {
        return type;
    }

    public MealEntry withId(long newId) {
        return new MealEntry(newId, date, type);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MealEntry)) {
            return false;
        }
        MealEntry entry = (MealEntry) other;
        return id == entry.id && date.equals(entry.date) && type == entry.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, date, type);
    }

    @Override
    public String toString() {
        return "MealEntry{" + type + " on " + date + '}';
    }
}
