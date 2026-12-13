package com.krishna.miniproj.core.split;

import com.krishna.miniproj.core.Money;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Core split maths. Every method is pure so it can be unit tested without Android.
 *
 * <p>Amounts are in paise and member ids are database row ids. Balance sign
 * convention: positive means the member should <em>receive</em> money, negative
 * means the member <em>owes</em> money.</p>
 */
public final class SplitEngine {

    private SplitEngine() {
    }

    /**
     * Splits {@code amountPaise} between the participants as evenly as possible.
     * Paise that cannot be divided exactly are handed out one at a time to the
     * lowest member ids, so the result always adds up to the original amount.
     */
    public static Map<Long, Long> equalSplit(long amountPaise, List<Long> participantIds) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        if (participantIds == null || participantIds.isEmpty()) {
            throw new IllegalArgumentException("Pick at least one member to share with");
        }
        List<Long> ids = new ArrayList<>(participantIds);
        Collections.sort(ids);
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("The same member is listed twice");
        }
        int count = ids.size();
        long base = amountPaise / count;
        long remainder = amountPaise % count;
        Map<Long, Long> shares = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            shares.put(ids.get(i), base + (i < remainder ? 1 : 0));
        }
        return shares;
    }

    /** Validates that custom shares are non-negative, non-empty and add up to the bill. */
    public static Map<Long, Long> customSplit(long amountPaise, Map<Long, Long> shares) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        if (shares == null || shares.isEmpty()) {
            throw new IllegalArgumentException("Enter a custom amount for every member");
        }
        long sum = 0;
        for (Map.Entry<Long, Long> entry : shares.entrySet()) {
            Long value = entry.getValue();
            if (value == null || value < 0) {
                throw new IllegalArgumentException("Custom amounts cannot be negative");
            }
            sum += value;
        }
        if (sum != amountPaise) {
            throw new IllegalArgumentException("Custom amounts must add up to " + Money.format(amountPaise)
                    + " (now " + Money.format(sum) + ")");
        }
        return new LinkedHashMap<>(shares);
    }

    /** The share each participant owes for one bill. */
    public static Map<Long, Long> sharesOf(SharedExpense expense) {
        if (expense.mode() == SplitMode.CUSTOM) {
            return customSplit(expense.amountPaise(), expense.customShares());
        }
        return equalSplit(expense.amountPaise(), expense.participantIds());
    }

    /**
     * Net balance of every member after the given bills and settlements.
     * Positive = should receive, negative = owes.
     */
    public static Map<Long, Long> computeBalances(Collection<SharedExpense> expenses,
                                                  Collection<Transfer> settlements) {
        Map<Long, Long> balances = new TreeMap<>();
        for (SharedExpense expense : expenses) {
            Map<Long, Long> shares = sharesOf(expense);
            long ownShare = shares.getOrDefault(expense.paidByMemberId(), 0L);
            balances.merge(expense.paidByMemberId(), expense.amountPaise() - ownShare, Long::sum);
            for (Map.Entry<Long, Long> entry : shares.entrySet()) {
                if (entry.getKey() != expense.paidByMemberId()) {
                    balances.merge(entry.getKey(), -entry.getValue(), Long::sum);
                }
            }
        }
        if (settlements != null) {
            for (Transfer transfer : settlements) {
                balances.merge(transfer.fromMemberId(), transfer.amountPaise(), Long::sum);
                balances.merge(transfer.toMemberId(), -transfer.amountPaise(), Long::sum);
            }
        }
        return balances;
    }

    /** Same as {@link #computeBalances} but every member id is present, even with a zero balance. */
    public static Map<Long, Long> balancesFor(Collection<SharedExpense> expenses,
                                              Collection<Long> memberIds,
                                              Collection<Transfer> settlements) {
        Map<Long, Long> balances = computeBalances(expenses, settlements);
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Long memberId : memberIds) {
            result.put(memberId, balances.getOrDefault(memberId, 0L));
        }
        for (Map.Entry<Long, Long> entry : balances.entrySet()) {
            result.putIfAbsent(entry.getKey(), entry.getValue());
        }
        return result;
    }

    /** How much one member paid out of their own pocket across all bills. */
    public static long totalPaidBy(Collection<SharedExpense> expenses, long memberId) {
        long total = 0;
        for (SharedExpense expense : expenses) {
            if (expense.paidByMemberId() == memberId) {
                total += expense.amountPaise();
            }
        }
        return total;
    }

    /** How much one member's share of all bills adds up to. */
    public static long totalShareOf(Collection<SharedExpense> expenses, long memberId) {
        long total = 0;
        for (SharedExpense expense : expenses) {
            total += sharesOf(expense).getOrDefault(memberId, 0L);
        }
        return total;
    }
}
