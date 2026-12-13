package com.krishna.miniproj.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class ExpenseSummaryTest {

    private final LocalDate day = LocalDate.of(2026, 1, 10);

    @Test
    public void addsUpEverything() {
        List<Expense> expenses = Arrays.asList(
                new Expense("Chai", Category.FOOD, 2000, day, ""),
                new Expense("Notes", Category.STATIONERY, 15000, day, ""));
        assertEquals(17000L, ExpenseSummary.total(expenses));
        assertEquals(0L, ExpenseSummary.total(Arrays.asList()));
    }

    @Test
    public void filtersByMonth() {
        List<Expense> expenses = Arrays.asList(
                new Expense("Chai", Category.FOOD, 2000, LocalDate.of(2026, 1, 31), ""),
                new Expense("Bus", Category.TRAVEL, 5000, LocalDate.of(2026, 2, 1), ""),
                new Expense("Mess", Category.MESS, 30000, LocalDate.of(2026, 2, 14), ""));
        assertEquals(2000L, ExpenseSummary.totalFor(expenses, YearMonth.of(2026, 1)));
        assertEquals(35000L, ExpenseSummary.totalFor(expenses, YearMonth.of(2026, 2)));
        assertEquals(0L, ExpenseSummary.totalFor(expenses, YearMonth.of(2025, 12)));
    }

    @Test
    public void groupsByCategoryInEnumOrder() {
        List<Expense> expenses = Arrays.asList(
                new Expense("Chai", Category.FOOD, 2000, day, ""),
                new Expense("Lunch", Category.FOOD, 3000, day, ""),
                new Expense("Bus", Category.TRAVEL, 5000, day, ""));
        Map<Category, Long> totals = ExpenseSummary.byCategory(expenses);
        assertEquals(Arrays.asList(Category.FOOD, Category.TRAVEL), Arrays.asList(totals.keySet().toArray()));
        assertEquals(5000L, (long) totals.get(Category.FOOD));
        assertEquals(5000L, (long) totals.get(Category.TRAVEL));
    }

    @Test
    public void findsTopCategory() {
        List<Expense> expenses = Arrays.asList(
                new Expense("Chai", Category.FOOD, 2000, day, ""),
                new Expense("Trip", Category.TRAVEL, 90000, day, ""));
        assertEquals(Category.TRAVEL, ExpenseSummary.topCategory(expenses));
        assertEquals(Category.OTHER, ExpenseSummary.topCategory(Arrays.asList()));
    }

    @Test
    public void listsNewestFirst() {
        List<Expense> expenses = Arrays.asList(
                new Expense("Old", Category.FOOD, 1000, LocalDate.of(2026, 3, 1), ""),
                new Expense("New", Category.FOOD, 1000, LocalDate.of(2026, 3, 9), ""),
                new Expense("Other month", Category.FOOD, 1000, LocalDate.of(2026, 4, 1), ""));
        List<Expense> march = ExpenseSummary.inMonth(expenses, YearMonth.of(2026, 3));
        assertEquals(2, march.size());
        assertEquals("New", march.get(0).title());
        assertEquals("Old", march.get(1).title());
    }

    @Test
    public void validatesExpenseInput() {
        assertThrows(IllegalArgumentException.class,
                () -> new Expense(" ", Category.FOOD, 1000, day, ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Expense("Chai", null, 1000, day, ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Expense("Chai", Category.FOOD, 0, day, ""));
        assertThrows(IllegalArgumentException.class,
                () -> new Expense("Chai", Category.FOOD, 1000, null, ""));
    }

    @Test
    public void trimsTextAndKeepsIdWhenCopied() {
        Expense expense = new Expense("  Chai  ", Category.FOOD, 2000, day, "  with friends ");
        assertEquals("Chai", expense.title());
        assertEquals("with friends", expense.note());
        assertEquals(7L, expense.withId(7L).id());
        assertEquals(expense.withId(7L), expense.withId(7L).withId(7L));
    }
}
