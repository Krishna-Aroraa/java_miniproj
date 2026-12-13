package com.krishna.miniproj.core.split;

/** A member's totals inside one group, ready for the group screen. */
public final class MemberBalance {

    private final long memberId;
    private final String name;
    private final long paidPaise;
    private final long sharePaise;
    private final long netPaise;

    public MemberBalance(long memberId, String name, long paidPaise, long sharePaise, long netPaise) {
        this.memberId = memberId;
        this.name = name;
        this.paidPaise = paidPaise;
        this.sharePaise = sharePaise;
        this.netPaise = netPaise;
    }

    public long memberId() {
        return memberId;
    }

    public String name() {
        return name;
    }

    public long paidPaise() {
        return paidPaise;
    }

    public long sharePaise() {
        return sharePaise;
    }

    public long netPaise() {
        return netPaise;
    }

    public boolean isSettled() {
        return netPaise == 0;
    }
}
