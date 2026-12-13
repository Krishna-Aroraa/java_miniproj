package com.krishna.miniproj.data;

/** A row of the group list screen. */
public final class GroupRow {

    private final long id;
    private final String name;
    private final int memberCount;
    private final long totalPaise;

    public GroupRow(long id, String name, int memberCount, long totalPaise) {
        this.id = id;
        this.name = name;
        this.memberCount = memberCount;
        this.totalPaise = totalPaise;
    }

    public long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public int memberCount() {
        return memberCount;
    }

    public long totalPaise() {
        return totalPaise;
    }
}
