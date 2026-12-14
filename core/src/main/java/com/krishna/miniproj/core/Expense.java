package com.krishna.miniproj.core;

import java.time.LocalDate;
import java.util.Objects;

/** One personal expense entry. Immutable; use {@link #withId(long)} after inserting. */
public final class Expense {

    private final long id;
    private final String title;
    private final Category category;
    private final long amountPaise;
    private final LocalDate date;
    private final String note;
    private final String photoUri;

    public Expense(String title, Category category, long amountPaise, LocalDate date, String note) {
        this(0L, title, category, amountPaise, date, note, "");
    }

    public Expense(long id, String title, Category category, long amountPaise, LocalDate date, String note) {
        this(id, title, category, amountPaise, date, note, "");
    }

    public Expense(long id, String title, Category category, long amountPaise, LocalDate date,
                   String note, String photoUri) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Give the expense a name");
        }
        if (category == null) {
            throw new IllegalArgumentException("Pick a category");
        }
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        if (date == null) {
            throw new IllegalArgumentException("Pick a date");
        }
        this.id = id;
        this.title = title.trim();
        this.category = category;
        this.amountPaise = amountPaise;
        this.date = date;
        this.note = note == null ? "" : note.trim();
        this.photoUri = photoUri == null ? "" : photoUri.trim();
    }

    public long id() {
        return id;
    }

    public String title() {
        return title;
    }

    public Category category() {
        return category;
    }

    public long amountPaise() {
        return amountPaise;
    }

    public LocalDate date() {
        return date;
    }

    public String note() {
        return note;
    }

    public String photoUri() {
        return photoUri;
    }

    public Expense withId(long newId) {
        return new Expense(newId, title, category, amountPaise, date, note, photoUri);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Expense)) {
            return false;
        }
        Expense expense = (Expense) other;
        return id == expense.id
                && amountPaise == expense.amountPaise
                && title.equals(expense.title)
                && category == expense.category
                && date.equals(expense.date)
                && note.equals(expense.note)
                && photoUri.equals(expense.photoUri);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, category, amountPaise, date, note, photoUri);
    }

    @Override
    public String toString() {
        return "Expense{" + title + ", " + category + ", " + Money.format(amountPaise) + " on " + date + '}';
    }
}
