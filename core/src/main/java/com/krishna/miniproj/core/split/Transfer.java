package com.krishna.miniproj.core.split;

import com.krishna.miniproj.core.Money;

import java.util.Objects;

/** A single "who pays whom" suggestion produced by {@link SettlementCalculator}. */
public final class Transfer {

    private final long fromMemberId;
    private final long toMemberId;
    private final long amountPaise;

    public Transfer(long fromMemberId, long toMemberId, long amountPaise) {
        if (fromMemberId == toMemberId) {
            throw new IllegalArgumentException("A person cannot pay themselves");
        }
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Transfer amount must be more than zero");
        }
        this.fromMemberId = fromMemberId;
        this.toMemberId = toMemberId;
        this.amountPaise = amountPaise;
    }

    public long fromMemberId() {
        return fromMemberId;
    }

    public long toMemberId() {
        return toMemberId;
    }

    public long amountPaise() {
        return amountPaise;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Transfer)) {
            return false;
        }
        Transfer transfer = (Transfer) other;
        return fromMemberId == transfer.fromMemberId
                && toMemberId == transfer.toMemberId
                && amountPaise == transfer.amountPaise;
    }

    @Override
    public int hashCode() {
        return Objects.hash(fromMemberId, toMemberId, amountPaise);
    }

    @Override
    public String toString() {
        return "Transfer{" + fromMemberId + " -> " + toMemberId + " : " + Money.format(amountPaise) + '}';
    }
}
