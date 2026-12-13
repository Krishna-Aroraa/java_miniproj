package com.krishna.miniproj.core.mess;

import java.time.YearMonth;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

/** Mess bill maths: meal counting, bill totals and equal sharing between students. */
public final class MessCalculator {

    private MessCalculator() {
    }

    /** Meals eaten in the given month. */
    public static int mealsIn(Collection<MealEntry> meals, YearMonth month) {
        int count = 0;
        for (MealEntry meal : meals) {
            if (YearMonth.from(meal.date()).equals(month)) {
                count++;
            }
        }
        return count;
    }

    /** Meal counts per meal type for one month, in enum order. */
    public static Map<MealType, Integer> mealsByType(Collection<MealEntry> meals, YearMonth month) {
        Map<MealType, Integer> counts = new EnumMap<>(MealType.class);
        for (MealType type : MealType.values()) {
            counts.put(type, 0);
        }
        for (MealEntry meal : meals) {
            if (YearMonth.from(meal.date()).equals(month)) {
                counts.merge(meal.type(), 1, Integer::sum);
            }
        }
        return counts;
    }

    /**
     * Builds the bill for one month.
     *
     * @param extrasPaise any one-off charges (guests, fines, special dinner)
     * @param paidPaise   money already handed to the mess
     */
    public static MessBill billFor(YearMonth month,
                                   MessSettings settings,
                                   Collection<MealEntry> meals,
                                   long extrasPaise,
                                   long paidPaise) {
        if (month == null) {
            throw new IllegalArgumentException("Pick a month");
        }
        if (settings == null) {
            throw new IllegalArgumentException("Set the mess charges first");
        }
        if (extrasPaise < 0) {
            throw new IllegalArgumentException("Extra charges cannot be negative");
        }
        if (paidPaise < 0) {
            throw new IllegalArgumentException("Paid amount cannot be negative");
        }
        int mealCount = mealsIn(meals, month);
        long mealCost = mealCount * settings.perMealPaise();
        return new MessBill(month, settings.monthlyFeePaise(), mealCount, mealCost, extrasPaise, paidPaise);
    }

    /**
     * Divides a mess total between students as evenly as possible.
     * The returned array always adds up to {@code totalPaise}.
     */
    public static long[] splitBetween(long totalPaise, int students) {
        if (totalPaise < 0) {
            throw new IllegalArgumentException("Total cannot be negative");
        }
        if (students <= 0) {
            throw new IllegalArgumentException("There must be at least one student");
        }
        long base = totalPaise / students;
        long remainder = totalPaise % students;
        long[] shares = new long[students];
        for (int i = 0; i < students; i++) {
            shares[i] = base + (i < remainder ? 1 : 0);
        }
        return shares;
    }
}
