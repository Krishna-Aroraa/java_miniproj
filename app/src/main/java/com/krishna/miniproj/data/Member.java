package com.krishna.miniproj.data;

/** A person inside a split group. */
public final class Member {

    private final long id;
    private final long groupId;
    private final String name;

    public Member(long id, long groupId, String name) {
        this.id = id;
        this.groupId = groupId;
        this.name = name;
    }

    public long id() {
        return id;
    }

    public long groupId() {
        return groupId;
    }

    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
