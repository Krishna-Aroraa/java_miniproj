package com.krishna.miniproj.core.mess;

/** How the mess charges: a fixed monthly fee plus a rate for every meal eaten. */
public final class MessSettings {

    private final long monthlyFeePaise;
    private final long perMealPaise;

    public MessSettings(long monthlyFeePaise, long perMealPaise) {
        if (monthlyFeePaise < 0) {
            throw new IllegalArgumentException("Monthly fee cannot be negative");
        }
        if (perMealPaise < 0) {
            throw new IllegalArgumentException("Per meal rate cannot be negative");
        }
        if (monthlyFeePaise == 0 && perMealPaise == 0) {
            throw new IllegalArgumentException("Set a monthly fee or a per-meal rate");
        }
        this.monthlyFeePaise = monthlyFeePaise;
        this.perMealPaise = perMealPaise;
    }

    public long monthlyFeePaise() {
        return monthlyFeePaise;
    }

    public long perMealPaise() {
        return perMealPaise;
    }
}
