package com.krishna.miniproj.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BudgetTest {

    @Test
    public void reportsRemainingAndOverspend() {
        Budget budget = new Budget(Money.parse("5000"));
        assertEquals(Money.parse("4000"), budget.remainingPaise(Money.parse("1000")));
        assertEquals(0L, budget.overspentPaise(Money.parse("1000")));
        assertEquals(Money.parse("250"), budget.overspentPaise(Money.parse("5250")));
        assertEquals(-Money.parse("250"), budget.remainingPaise(Money.parse("5250")));
    }

    @Test
    public void progressIsClamped() {
        Budget budget = new Budget(10000);
        assertEquals(0, budget.usedPercent(0));
        assertEquals(50, budget.usedPercent(5000));
        assertEquals(100, budget.usedPercent(10000));
        assertEquals(100, budget.usedPercent(99999));
    }

    @Test
    public void handlesZeroBudget() {
        Budget budget = new Budget(0);
        assertEquals(0, budget.usedPercent(0));
        assertEquals(100, budget.usedPercent(500));
        assertTrue(budget.isWithinLimit(0));
        assertFalse(budget.isWithinLimit(1));
    }

    @Test
    public void rejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class, () -> new Budget(-1));
    }
}
