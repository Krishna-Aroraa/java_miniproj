package com.krishna.miniproj.core;

/**
 * A monthly spending limit. The dashboard shows how much of it is left; the
 * remaining amount is never negative because overspending is reported separately.
 */
public final class Budget {

    private final long limitPaise;

    public Budget(long limitPaise) {
        if (limitPaise < 0) {
            throw new IllegalArgumentException("Budget cannot be negative");
        }
        this.limitPaise = limitPaise;
    }

    public long limitPaise() {
        return limitPaise;
    }

    public long remainingPaise(long spentPaise) {
        return limitPaise - spentPaise;
    }

    public long overspentPaise(long spentPaise) {
        return Math.max(0, spentPaise - limitPaise);
    }

    /** 0..100, clamped so a progress bar never overflows. */
    public int usedPercent(long spentPaise) {
        if (limitPaise <= 0) {
            return spentPaise > 0 ? 100 : 0;
        }
        int percent = (int) Math.round(spentPaise * 100.0 / limitPaise);
        return Math.max(0, Math.min(100, percent));
    }

    public boolean isWithinLimit(long spentPaise) {
        return spentPaise <= limitPaise;
    }
}
