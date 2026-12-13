package com.krishna.miniproj.core.split;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

public class SettlementCalculatorTest {

    @Test
    public void settlesASimpleDebt() {
        Map<Long, Long> balances = new LinkedHashMap<>();
        balances.put(1L, 10000L);
        balances.put(2L, -10000L);
        List<Transfer> transfers = SettlementCalculator.settle(balances);
        assertEquals(1, transfers.size());
        assertEquals(new Transfer(2L, 1L, 10000L), transfers.get(0));
    }

    @Test
    public void matchesManyDebtorsWithFewestPayments() {
        Map<Long, Long> balances = new LinkedHashMap<>();
        balances.put(1L, 30000L);
        balances.put(2L, -10000L);
        balances.put(3L, -10000L);
        balances.put(4L, -10000L);
        List<Transfer> transfers = SettlementCalculator.settle(balances);
        assertEquals(3, transfers.size());
        assertEquals(0L, sum(balances) - applyTransfers(balances, transfers));
    }

    @Test
    public void nothingToDoWhenEveryoneIsEven() {
        Map<Long, Long> balances = new LinkedHashMap<>();
        balances.put(1L, 0L);
        balances.put(2L, 0L);
        assertTrue(SettlementCalculator.settle(balances).isEmpty());
        assertTrue(SettlementCalculator.allSettled(balances));
        assertTrue(SettlementCalculator.allSettled(Collections.emptyMap()));
    }

    @Test
    public void rejectsUnbalancedInput() {
        Map<Long, Long> balances = new LinkedHashMap<>();
        balances.put(1L, 100L);
        balances.put(2L, -50L);
        assertThrows(IllegalArgumentException.class, () -> SettlementCalculator.settle(balances));
        assertThrows(IllegalArgumentException.class, () -> SettlementCalculator.settle(null));
        assertFalse(SettlementCalculator.allSettled(balances));
    }

    @Test
    public void everyRandomGroupSettlesCompletely() {
        Random random = new Random(42);
        for (int round = 0; round < 200; round++) {
            int members = 2 + random.nextInt(7);
            List<SharedExpense> bills = new ArrayList<>();
            for (int i = 0; i < 1 + random.nextInt(6); i++) {
                List<Long> participants = new ArrayList<>();
                for (long id = 1; id <= members; id++) {
                    participants.add(id);
                }
                Collections.shuffle(participants, random);
                participants = participants.subList(0, 1 + random.nextInt(members));
                long payer = participants.get(random.nextInt(participants.size()));
                long amount = Money.randomPaise(random, 100, 500000);
                bills.add(SharedExpense.equal(i, 1, "Bill " + i, amount, payer, participants,
                        java.time.LocalDate.of(2026, 1, 1).plusDays(i)));
            }
            Map<Long, Long> balances = SplitEngine.computeBalances(bills, null);
            assertEquals(0L, sum(balances));

            List<Transfer> transfers = SettlementCalculator.settle(balances);
            assertTrue("Too many transfers: " + transfers.size(),
                    transfers.size() <= balances.size() - 1);
            assertEquals(0L, applyTransfers(balances, transfers));
            for (Transfer transfer : transfers) {
                assertFalse(transfer.fromMemberId() == transfer.toMemberId());
            }
        }
    }

    /** Applies the transfers and returns the sum of the resulting balances. */
    private static long applyTransfers(Map<Long, Long> balances, List<Transfer> transfers) {
        Map<Long, Long> copy = new TreeMap<>(balances);
        for (Transfer transfer : transfers) {
            copy.merge(transfer.fromMemberId(), transfer.amountPaise(), Long::sum);
            copy.merge(transfer.toMemberId(), -transfer.amountPaise(), Long::sum);
        }
        return sum(copy);
    }

    private static long sum(Map<Long, Long> values) {
        long total = 0;
        for (Long value : values.values()) {
            total += value;
        }
        return total;
    }

    private static final class Money {
        static long randomPaise(Random random, long min, long max) {
            return min + (long) (random.nextDouble() * (max - min));
        }
    }
}
