package com.krishna.miniproj.core.mess;

import com.krishna.miniproj.core.Money;

import java.time.YearMonth;

/** The mess bill for one month, already broken into the parts the UI shows. */
public final class MessBill {

    private final YearMonth month;
    private final long monthlyFeePaise;
    private final int mealCount;
    private final long mealCostPaise;
    private final long extraChargesPaise;
    private final long paidPaise;

    public MessBill(YearMonth month,
                    long monthlyFeePaise,
                    int mealCount,
                    long mealCostPaise,
                    long extraChargesPaise,
                    long paidPaise) {
        this.month = month;
        this.monthlyFeePaise = monthlyFeePaise;
        this.mealCount = mealCount;
        this.mealCostPaise = mealCostPaise;
        this.extraChargesPaise = extraChargesPaise;
        this.paidPaise = paidPaise;
    }

    public YearMonth month() {
        return month;
    }

    public long monthlyFeePaise() {
        return monthlyFeePaise;
    }

    public int mealCount() {
        return mealCount;
    }

    public long mealCostPaise() {
        return mealCostPaise;
    }

    public long extraChargesPaise() {
        return extraChargesPaise;
    }

    public long paidPaise() {
        return paidPaise;
    }

    /** Fixed fee + meal cost + extras. */
    public long totalPaise() {
        return monthlyFeePaise + mealCostPaise + extraChargesPaise;
    }

    /** Positive means still to pay, negative means advance paid. */
    public long balanceDuePaise() {
        return totalPaise() - paidPaise;
    }

    public boolean isSettled() {
        return balanceDuePaise() == 0;
    }

    public String summary() {
        return "Bill " + Money.format(totalPaise()) + " - paid " + Money.format(paidPaise)
                + " = " + Money.format(balanceDuePaise()) + (balanceDuePaise() > 0 ? " pending" : " clear");
    }
}
