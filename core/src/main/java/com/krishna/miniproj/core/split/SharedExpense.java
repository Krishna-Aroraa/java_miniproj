package com.krishna.miniproj.core.split;

import com.krishna.miniproj.core.Money;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A bill that was paid by one member of a group but shared with several members.
 * Custom shares must always add up to the bill amount.
 */
public final class SharedExpense {

    private final long id;
    private final long groupId;
    private final String description;
    private final long amountPaise;
    private final long paidByMemberId;
    private final List<Long> participantIds;
    private final SplitMode mode;
    private final Map<Long, Long> customShares;
    private final LocalDate date;

    private SharedExpense(long id,
                          long groupId,
                          String description,
                          long amountPaise,
                          long paidByMemberId,
                          List<Long> participantIds,
                          SplitMode mode,
                          Map<Long, Long> customShares,
                          LocalDate date) {
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Give the bill a name");
        }
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        if (date == null) {
            throw new IllegalArgumentException("Pick a date");
        }
        if (participantIds == null || participantIds.isEmpty()) {
            throw new IllegalArgumentException("Pick at least one member to share with");
        }
        if (mode == SplitMode.CUSTOM) {
            if (customShares == null || customShares.isEmpty()) {
                throw new IllegalArgumentException("Enter a custom amount for every member");
            }
            long sum = 0;
            for (Long value : customShares.values()) {
                if (value == null || value < 0) {
                    throw new IllegalArgumentException("Custom amounts cannot be negative");
                }
                sum += value;
            }
            if (sum != amountPaise) {
                throw new IllegalArgumentException("Custom amounts must add up to "
                        + Money.format(amountPaise) + " (now " + Money.format(sum) + ")");
            }
        }
        this.id = id;
        this.groupId = groupId;
        this.description = description.trim();
        this.amountPaise = amountPaise;
        this.paidByMemberId = paidByMemberId;
        this.participantIds = Collections.unmodifiableList(new ArrayList<>(participantIds));
        this.mode = mode == null ? SplitMode.EQUAL : mode;
        this.customShares = customShares == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<>(customShares));
        this.date = date;
    }

    public static SharedExpense equal(long id,
                                      long groupId,
                                      String description,
                                      long amountPaise,
                                      long paidByMemberId,
                                      List<Long> participantIds,
                                      LocalDate date) {
        return new SharedExpense(id, groupId, description, amountPaise, paidByMemberId,
                participantIds, SplitMode.EQUAL, Collections.emptyMap(), date);
    }

    public static SharedExpense custom(long id,
                                       long groupId,
                                       String description,
                                       long amountPaise,
                                       long paidByMemberId,
                                       List<Long> participantIds,
                                       Map<Long, Long> customShares,
                                       LocalDate date) {
        return new SharedExpense(id, groupId, description, amountPaise, paidByMemberId,
                participantIds, SplitMode.CUSTOM, customShares, date);
    }

    public long id() {
        return id;
    }

    public long groupId() {
        return groupId;
    }

    public String description() {
        return description;
    }

    public long amountPaise() {
        return amountPaise;
    }

    public long paidByMemberId() {
        return paidByMemberId;
    }

    public List<Long> participantIds() {
        return participantIds;
    }

    public SplitMode mode() {
        return mode;
    }

    public Map<Long, Long> customShares() {
        return customShares;
    }

    public LocalDate date() {
        return date;
    }

    public SharedExpense withId(long newId) {
        return new SharedExpense(newId, groupId, description, amountPaise, paidByMemberId,
                participantIds, mode, customShares, date);
    }

    @Override
    public String toString() {
        return "SharedExpense{" + description + ", " + Money.format(amountPaise) + ", paid by " + paidByMemberId + '}';
    }
}
