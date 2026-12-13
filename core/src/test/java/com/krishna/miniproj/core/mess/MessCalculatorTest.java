package com.krishna.miniproj.core.mess;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.krishna.miniproj.core.Money;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Map;

public class MessCalculatorTest {

    private final YearMonth feb = YearMonth.of(2026, 2);

    private MealEntry meal(int day, MealType type) {
        return new MealEntry(LocalDate.of(2026, 2, day), type);
    }

    @Test
    public void countsMealsOnlyForTheGivenMonth() {
        java.util.List<MealEntry> meals = Arrays.asList(
                meal(1, MealType.BREAKFAST),
                meal(1, MealType.DINNER),
                new MealEntry(LocalDate.of(2026, 3, 1), MealType.LUNCH));
        assertEquals(2, MessCalculator.mealsIn(meals, feb));
        assertEquals(0, MessCalculator.mealsIn(meals, YearMonth.of(2026, 4)));
    }

    @Test
    public void countsMealsByType() {
        java.util.List<MealEntry> meals = Arrays.asList(
                meal(1, MealType.BREAKFAST),
                meal(2, MealType.LUNCH),
                meal(3, MealType.LUNCH),
                meal(4, MealType.DINNER));
        Map<MealType, Integer> counts = MessCalculator.mealsByType(meals, feb);
        assertEquals(1, (int) counts.get(MealType.BREAKFAST));
        assertEquals(2, (int) counts.get(MealType.LUNCH));
        assertEquals(1, (int) counts.get(MealType.DINNER));
    }

    @Test
    public void buildsMonthlyBill() {
        java.util.List<MealEntry> meals = Arrays.asList(
                meal(1, MealType.LUNCH), meal(2, MealType.DINNER), meal(3, MealType.LUNCH));
        MessSettings settings = new MessSettings(Money.parse("1500"), Money.parse("40"));
        MessBill bill = MessCalculator.billFor(feb, settings, meals, Money.parse("100"), Money.parse("1000"));
        assertEquals(3, bill.mealCount());
        assertEquals(Money.parse("120"), bill.mealCostPaise());
        assertEquals(Money.parse("1720"), bill.totalPaise());
        assertEquals(Money.parse("720"), bill.balanceDuePaise());
        assertFalse(bill.isSettled());
    }

    @Test
    public void advancePaymentShowsClearBill() {
        MessSettings settings = new MessSettings(Money.parse("1500"), 0);
        MessBill bill = MessCalculator.billFor(feb, settings, Arrays.asList(), 0, Money.parse("1500"));
        assertEquals(Money.parse("1500"), bill.totalPaise());
        assertEquals(0L, bill.balanceDuePaise());
        assertTrue(bill.isSettled());
    }

    @Test
    public void splitsMessTotalWithRemainder() {
        long[] shares = MessCalculator.splitBetween(10000, 3);
        assertArrayEquals(new long[]{3334, 3333, 3333}, shares);
        assertEquals(10000L, shares[0] + shares[1] + shares[2]);
        assertArrayEquals(new long[]{5000}, MessCalculator.splitBetween(5000, 1));
        assertArrayEquals(new long[]{0, 0}, MessCalculator.splitBetween(0, 2));
    }

    @Test
    public void validatesSettingsAndBillArguments() {
        assertThrows(IllegalArgumentException.class, () -> new MessSettings(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new MessSettings(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> new MessSettings(10, -1));
        assertThrows(IllegalArgumentException.class, () -> MessCalculator.splitBetween(100, 0));
        assertThrows(IllegalArgumentException.class, () -> MessCalculator.splitBetween(-1, 1));
        assertThrows(IllegalArgumentException.class,
                () -> MessCalculator.billFor(feb, new MessSettings(100, 10), Arrays.asList(), -5, 0));
        assertThrows(IllegalArgumentException.class,
                () -> MessCalculator.billFor(feb, new MessSettings(100, 10), Arrays.asList(), 0, -5));
        assertThrows(IllegalArgumentException.class,
                () -> MessCalculator.billFor(null, new MessSettings(100, 10), Arrays.asList(), 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> MessCalculator.billFor(feb, null, Arrays.asList(), 0, 0));
    }

    @Test
    public void mealEntryValidatesItself() {
        assertThrows(IllegalArgumentException.class, () -> new MealEntry(null, MealType.LUNCH));
        assertThrows(IllegalArgumentException.class, () -> new MealEntry(LocalDate.of(2026, 1, 1), null));
    }
}
