package com.krishna.miniproj.core.split;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Turns a set of net balances into the smallest sensible list of payments.
 * The greedy "largest debtor pays largest creditor" strategy never needs more
 * than {@code creditors + debtors - 1} transfers.
 */
public final class SettlementCalculator {

    private SettlementCalculator() {
    }

    public static List<Transfer> settle(Map<Long, Long> balances) {
        if (balances == null) {
            throw new IllegalArgumentException("No balances to settle");
        }
        long sum = 0;
        for (Long value : balances.values()) {
            sum += value;
        }
        if (sum != 0) {
            throw new IllegalArgumentException("Balances must add up to zero");
        }

        List<long[]> debtors = new ArrayList<>();
        List<long[]> creditors = new ArrayList<>();
        for (Map.Entry<Long, Long> entry : balances.entrySet()) {
            long value = entry.getValue();
            if (value < 0) {
                debtors.add(new long[]{entry.getKey(), -value});
            } else if (value > 0) {
                creditors.add(new long[]{entry.getKey(), value});
            }
        }
        Comparator<long[]> biggestFirst = (a, b) -> {
            int byAmount = Long.compare(b[1], a[1]);
            return byAmount != 0 ? byAmount : Long.compare(a[0], b[0]);
        };
        debtors.sort(biggestFirst);
        creditors.sort(biggestFirst);

        List<Transfer> transfers = new ArrayList<>();
        int debtorIndex = 0;
        int creditorIndex = 0;
        while (debtorIndex < debtors.size() && creditorIndex < creditors.size()) {
            long[] debtor = debtors.get(debtorIndex);
            long[] creditor = creditors.get(creditorIndex);
            long amount = Math.min(debtor[1], creditor[1]);
            if (amount > 0) {
                transfers.add(new Transfer(debtor[0], creditor[0], amount));
                debtor[1] -= amount;
                creditor[1] -= amount;
            }
            if (debtor[1] == 0) {
                debtorIndex++;
            }
            if (creditor[1] == 0) {
                creditorIndex++;
            }
        }
        return transfers;
    }

    /** True when every balance is zero, i.e. nobody owes anybody. */
    public static boolean allSettled(Map<Long, Long> balances) {
        if (balances == null) {
            return true;
        }
        for (Long value : balances.values()) {
            if (value != 0) {
                return false;
            }
        }
        return true;
    }
}
