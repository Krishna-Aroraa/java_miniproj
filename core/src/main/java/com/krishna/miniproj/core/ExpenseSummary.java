package com.krishna.miniproj.core;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Read-only aggregations used by the dashboard and the expense list. */
public final class ExpenseSummary {

    private ExpenseSummary() {
    }

    public static long total(Collection<Expense> expenses) {
        long total = 0;
        for (Expense expense : expenses) {
            total += expense.amountPaise();
        }
        return total;
    }

    public static long totalFor(Collection<Expense> expenses, YearMonth month) {
        long total = 0;
        for (Expense expense : expenses) {
            if (YearMonth.from(expense.date()).equals(month)) {
                total += expense.amountPaise();
            }
        }
        return total;
    }

    /** Category totals in enum order, skipping categories with no spending. */
    public static Map<Category, Long> byCategory(Collection<Expense> expenses) {
        Map<Category, Long> totals = new EnumMap<>(Category.class);
        for (Expense expense : expenses) {
            totals.merge(expense.category(), expense.amountPaise(), Long::sum);
        }
        return totals;
    }

    public static Map<Category, Long> byCategoryFor(Collection<Expense> expenses, YearMonth month) {
        List<Expense> filtered = new ArrayList<>();
        for (Expense expense : expenses) {
            if (YearMonth.from(expense.date()).equals(month)) {
                filtered.add(expense);
            }
        }
        return byCategory(filtered);
    }

    /** Expenses of the given month, newest first. */
    public static List<Expense> inMonth(Collection<Expense> expenses, YearMonth month) {
        List<Expense> filtered = new ArrayList<>();
        for (Expense expense : expenses) {
            if (YearMonth.from(expense.date()).equals(month)) {
                filtered.add(expense);
            }
        }
        filtered.sort(Comparator.comparing(Expense::date).reversed()
                .thenComparing(Expense::id, Comparator.reverseOrder()));
        return filtered;
    }

    /** The category with the highest total, or {@link Category#OTHER} when there is no data. */
    public static Category topCategory(Collection<Expense> expenses) {
        Category best = Category.OTHER;
        long bestTotal = -1;
        for (Map.Entry<Category, Long> entry : byCategory(expenses).entrySet()) {
            if (entry.getValue() > bestTotal) {
                bestTotal = entry.getValue();
                best = entry.getKey();
            }
        }
        return best;
    }
}
