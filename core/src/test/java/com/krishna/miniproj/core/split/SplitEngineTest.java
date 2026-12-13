package com.krishna.miniproj.core.split;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.krishna.miniproj.core.Money;

import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SplitEngineTest {

    private final LocalDate day = LocalDate.of(2026, 2, 10);

    @Test
    public void splitsEquallyWhenItDividesExactly() {
        Map<Long, Long> shares = SplitEngine.equalSplit(30000, Arrays.asList(1L, 2L, 3L));
        assertEquals(3, shares.size());
        for (Long value : shares.values()) {
            assertEquals(10000L, (long) value);
        }
    }

    @Test
    public void spreadsLeftoverPaiseAndKeepsTotal() {
        Map<Long, Long> shares = SplitEngine.equalSplit(10000, Arrays.asList(3L, 1L, 2L));
        assertEquals(3334L, (long) shares.get(1L));
        assertEquals(3333L, (long) shares.get(2L));
        assertEquals(3333L, (long) shares.get(3L));
        assertEquals(10000L, sum(shares));
    }

    @Test
    public void equalSplitNeedsValidMembers() {
        assertThrows(IllegalArgumentException.class,
                () -> SplitEngine.equalSplit(1000, Collections.emptyList()));
        assertThrows(IllegalArgumentException.class,
                () -> SplitEngine.equalSplit(0, Arrays.asList(1L)));
        assertThrows(IllegalArgumentException.class,
                () -> SplitEngine.equalSplit(1000, Arrays.asList(1L, 1L)));
    }

    @Test
    public void customSplitMustAddUp() {
        Map<Long, Long> shares = new LinkedHashMap<>();
        shares.put(1L, 6000L);
        shares.put(2L, 4000L);
        assertEquals(shares, SplitEngine.customSplit(10000, shares));

        Map<Long, Long> wrong = new LinkedHashMap<>();
        wrong.put(1L, 6000L);
        wrong.put(2L, 3000L);
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> SplitEngine.customSplit(10000, wrong));
        assertTrue(error.getMessage().contains("must add up to"));
    }

    @Test
    public void customSplitRejectsNegativeShares() {
        Map<Long, Long> shares = new LinkedHashMap<>();
        shares.put(1L, 12000L);
        shares.put(2L, -2000L);
        assertThrows(IllegalArgumentException.class, () -> SplitEngine.customSplit(10000, shares));
    }

    @Test
    public void balanceOfOneBillSplitsThreeWays() {
        // A pays 300 for chai shared by A, B and C.
        SharedExpense chai = SharedExpense.equal(1, 1, "Chai", 30000, 1L,
                Arrays.asList(1L, 2L, 3L), day);
        Map<Long, Long> balances = SplitEngine.computeBalances(Collections.singletonList(chai), null);
        assertEquals(20000L, (long) balances.get(1L));
        assertEquals(-10000L, (long) balances.get(2L));
        assertEquals(-10000L, (long) balances.get(3L));
        assertEquals(0L, sum(balances));
    }

    @Test
    public void customSharesAreUsedForBalances() {
        // B pays 500; A's share is 400, B's own share 100.
        Map<Long, Long> shares = new LinkedHashMap<>();
        shares.put(1L, 40000L);
        shares.put(2L, 10000L);
        SharedExpense bill = SharedExpense.custom(1, 1, "Cab", 50000, 2L,
                Arrays.asList(1L, 2L), shares, day);
        Map<Long, Long> balances = SplitEngine.computeBalances(Collections.singletonList(bill), null);
        assertEquals(-40000L, (long) balances.get(1L));
        assertEquals(40000L, (long) balances.get(2L));
    }

    @Test
    public void settlementsReduceBalances() {
        SharedExpense chai = SharedExpense.equal(1, 1, "Chai", 30000, 1L,
                Arrays.asList(1L, 2L), day);
        Map<Long, Long> before = SplitEngine.computeBalances(Collections.singletonList(chai), null);
        assertEquals(-15000L, (long) before.get(2L));

        Map<Long, Long> after = SplitEngine.computeBalances(Collections.singletonList(chai),
                Collections.singletonList(new Transfer(2L, 1L, 15000)));
        assertEquals(0L, (long) after.get(1L));
        assertEquals(0L, (long) after.get(2L));
        assertTrue(SettlementCalculator.allSettled(after));
    }

    @Test
    public void balancesForIncludesMembersWithNoBills() {
        SharedExpense chai = SharedExpense.equal(1, 1, "Chai", 20000, 1L,
                Arrays.asList(1L, 2L), day);
        Map<Long, Long> balances = SplitEngine.balancesFor(Collections.singletonList(chai),
                Arrays.asList(1L, 2L, 3L), null);
        assertEquals(3, balances.size());
        assertEquals(0L, (long) balances.get(3L));
    }

    @Test
    public void computesPaidAndShareTotals() {
        List<SharedExpense> bills = Arrays.asList(
                SharedExpense.equal(1, 1, "Chai", 30000, 1L, Arrays.asList(1L, 2L, 3L), day),
                SharedExpense.equal(2, 1, "Autorickshaw", 9000, 2L, Arrays.asList(1L, 3L), day));
        assertEquals(39000L, SplitEngine.totalPaidBy(bills, 1L) + SplitEngine.totalPaidBy(bills, 2L));
        assertEquals(30000L, SplitEngine.totalPaidBy(bills, 1L));
        assertEquals(9000L, SplitEngine.totalPaidBy(bills, 2L));
        assertEquals(0L, SplitEngine.totalPaidBy(bills, 3L));
        assertEquals(10000L + 4500L, SplitEngine.totalShareOf(bills, 1L));
        assertEquals(10000L, SplitEngine.totalShareOf(bills, 2L));
        assertEquals(10000L + 4500L, SplitEngine.totalShareOf(bills, 3L));
    }

    @Test
    public void sharedExpenseFactoriesValidate() {
        assertThrows(IllegalArgumentException.class,
                () -> SharedExpense.equal(0, 1, " ", 1000, 1L, Arrays.asList(1L), day));
        assertThrows(IllegalArgumentException.class,
                () -> SharedExpense.equal(0, 1, "Chai", 0, 1L, Arrays.asList(1L), day));
        assertThrows(IllegalArgumentException.class,
                () -> SharedExpense.equal(0, 1, "Chai", 1000, 1L, Collections.emptyList(), day));
    }

    private static long sum(Map<Long, Long> values) {
        long total = 0;
        for (Long value : values.values()) {
            total += value;
        }
        return total;
    }
}
