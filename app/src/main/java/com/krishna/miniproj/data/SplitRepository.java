package com.krishna.miniproj.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.krishna.miniproj.core.split.SharedExpense;
import com.krishna.miniproj.core.split.SplitEngine;
import com.krishna.miniproj.core.split.SplitMode;
import com.krishna.miniproj.core.split.Transfer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Groups, members, shared bills and settlements. Balance maths lives in the core module. */
public class SplitRepository {

    private final DbHelper helper;

    public SplitRepository(DbHelper helper) {
        this.helper = helper;
    }

    public List<GroupRow> groups() {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<GroupRow> groups = new ArrayList<>();
        String sql = "SELECT g._id, g.name,"
                + " (SELECT COUNT(*) FROM members m WHERE m.group_id = g._id) AS member_count,"
                + " (SELECT IFNULL(SUM(e.amount_paise), 0) FROM split_expenses e"
                + "   WHERE e.group_id = g._id) AS total_paise"
                + " FROM groups g ORDER BY g._id DESC";
        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                groups.add(new GroupRow(cursor.getLong(0), cursor.getString(1),
                        cursor.getInt(2), cursor.getLong(3)));
            }
        }
        return groups;
    }

    public GroupRow group(long groupId) {
        for (GroupRow row : groups()) {
            if (row.id() == groupId) {
                return row;
            }
        }
        return null;
    }

    public long createGroup(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Give the group a name");
        }
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        values.put("created_at", LocalDate.now().toString());
        return helper.getWritableDatabase().insertOrThrow("groups", null, values);
    }

    public void renameGroup(long groupId, String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Give the group a name");
        }
        ContentValues values = new ContentValues();
        values.put("name", name.trim());
        helper.getWritableDatabase().update("groups", values, "_id = ?",
                new String[]{String.valueOf(groupId)});
    }

    public void deleteGroup(long groupId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            String[] args = {String.valueOf(groupId)};
            db.delete("split_shares", "expense_id IN"
                    + " (SELECT _id FROM split_expenses WHERE group_id = ?)", args);
            db.delete("settlements", "group_id = ?", args);
            db.delete("split_expenses", "group_id = ?", args);
            db.delete("members", "group_id = ?", args);
            db.delete("groups", "_id = ?", args);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Member> members(long groupId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Member> members = new ArrayList<>();
        try (Cursor cursor = db.query("members", new String[]{"_id", "group_id", "name"},
                "group_id = ?", new String[]{String.valueOf(groupId)}, null, null, "_id ASC")) {
            while (cursor.moveToNext()) {
                members.add(new Member(cursor.getLong(0), cursor.getLong(1), cursor.getString(2)));
            }
        }
        return members;
    }

    public Member member(long memberId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.query("members", new String[]{"_id", "group_id", "name"},
                "_id = ?", new String[]{String.valueOf(memberId)}, null, null, null)) {
            return cursor.moveToFirst() ? new Member(cursor.getLong(0), cursor.getLong(1), cursor.getString(2)) : null;
        }
    }

    public long addMember(long groupId, String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter a member name");
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        for (Member existing : members(groupId)) {
            if (existing.name().equalsIgnoreCase(name.trim())) {
                throw new IllegalArgumentException("That member is already in the group");
            }
        }
        ContentValues values = new ContentValues();
        values.put("group_id", groupId);
        values.put("name", name.trim());
        return db.insertOrThrow("members", null, values);
    }

    /** True when the member has no bills or settlements pointing at them. */
    public boolean canDeleteMember(long memberId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        long references = 0;
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM split_shares WHERE member_id = ?",
                new String[]{String.valueOf(memberId)})) {
            if (cursor.moveToFirst()) {
                references += cursor.getLong(0);
            }
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM split_expenses WHERE paid_by = ?",
                new String[]{String.valueOf(memberId)})) {
            if (cursor.moveToFirst()) {
                references += cursor.getLong(0);
            }
        }
        try (Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM settlements WHERE from_member = ? OR to_member = ?",
                new String[]{String.valueOf(memberId), String.valueOf(memberId)})) {
            if (cursor.moveToFirst()) {
                references += cursor.getLong(0);
            }
        }
        return references == 0;
    }

    /** Removes the member, or returns false when they are part of existing bills. */
    public boolean deleteMember(long memberId) {
        if (!canDeleteMember(memberId)) {
            return false;
        }
        helper.getWritableDatabase().delete("members", "_id = ?",
                new String[]{String.valueOf(memberId)});
        return true;
    }

    public long addExpense(long groupId,
                           String description,
                           long amountPaise,
                           long paidByMemberId,
                           List<Long> participantIds,
                           SplitMode mode,
                           Map<Long, Long> customShares,
                           LocalDate date) {
        SharedExpense expense = mode == SplitMode.CUSTOM
                ? SharedExpense.custom(0, groupId, description, amountPaise, paidByMemberId,
                participantIds, customShares, date)
                : SharedExpense.equal(0, groupId, description, amountPaise, paidByMemberId,
                participantIds, date);
        Map<Long, Long> shares = SplitEngine.sharesOf(expense);

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("group_id", groupId);
            values.put("description", expense.description());
            values.put("amount_paise", expense.amountPaise());
            values.put("paid_by", expense.paidByMemberId());
            values.put("split_mode", expense.mode().name());
            values.put("expense_date", date.toString());
            long expenseId = db.insertOrThrow("split_expenses", null, values);
            for (Map.Entry<Long, Long> entry : shares.entrySet()) {
                ContentValues shareValues = new ContentValues();
                shareValues.put("expense_id", expenseId);
                shareValues.put("member_id", entry.getKey());
                shareValues.put("share_paise", entry.getValue());
                db.insertOrThrow("split_shares", null, shareValues);
            }
            db.setTransactionSuccessful();
            return expenseId;
        } finally {
            db.endTransaction();
        }
    }

    public List<SharedExpense> expenses(long groupId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<SharedExpense> expenses = new ArrayList<>();
        try (Cursor cursor = db.query("split_expenses", null, "group_id = ?",
                new String[]{String.valueOf(groupId)}, null, null,
                "expense_date DESC, _id DESC")) {
            while (cursor.moveToNext()) {
                long expenseId = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
                String modeName = cursor.getString(cursor.getColumnIndexOrThrow("split_mode"));
                SplitMode mode = SplitMode.CUSTOM.name().equals(modeName) ? SplitMode.CUSTOM : SplitMode.EQUAL;
                Map<Long, Long> shares = sharesOf(db, expenseId);
                List<Long> participants = new ArrayList<>(shares.keySet());
                expenses.add(mode == SplitMode.CUSTOM
                        ? SharedExpense.custom(expenseId, groupId,
                        cursor.getString(cursor.getColumnIndexOrThrow("description")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("amount_paise")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("paid_by")),
                        participants, shares,
                        LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("expense_date"))))
                        : SharedExpense.equal(expenseId, groupId,
                        cursor.getString(cursor.getColumnIndexOrThrow("description")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("amount_paise")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("paid_by")),
                        participants,
                        LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("expense_date")))));
            }
        }
        return expenses;
    }

    public void deleteExpense(long expenseId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("split_shares", "expense_id = ?", new String[]{String.valueOf(expenseId)});
            db.delete("split_expenses", "_id = ?", new String[]{String.valueOf(expenseId)});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Transfer> settlements(long groupId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Transfer> transfers = new ArrayList<>();
        try (Cursor cursor = db.query("settlements", null, "group_id = ?",
                new String[]{String.valueOf(groupId)}, null, null, "_id ASC")) {
            while (cursor.moveToNext()) {
                transfers.add(new Transfer(
                        cursor.getLong(cursor.getColumnIndexOrThrow("from_member")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("to_member")),
                        cursor.getLong(cursor.getColumnIndexOrThrow("amount_paise"))));
            }
        }
        return transfers;
    }

    public int settlementCount(long groupId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM settlements WHERE group_id = ?",
                new String[]{String.valueOf(groupId)})) {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        }
    }

    public void addSettlement(long groupId, long fromMemberId, long toMemberId,
                              long amountPaise, LocalDate date) {
        Transfer transfer = new Transfer(fromMemberId, toMemberId, amountPaise);
        ContentValues values = new ContentValues();
        values.put("group_id", groupId);
        values.put("from_member", transfer.fromMemberId());
        values.put("to_member", transfer.toMemberId());
        values.put("amount_paise", transfer.amountPaise());
        values.put("paid_on", date.toString());
        helper.getWritableDatabase().insertOrThrow("settlements", null, values);
    }

    /** Net balances including settlements: positive means the member gets money back. */
    public Map<Long, Long> balances(long groupId) {
        List<Member> members = members(groupId);
        List<Long> ids = new ArrayList<>();
        for (Member member : members) {
            ids.add(member.id());
        }
        return SplitEngine.balancesFor(expenses(groupId), ids, settlements(groupId));
    }

    /** Every rupee that is still waiting to move between members, across all groups. */
    public long pendingTotalPaise() {
        long total = 0;
        for (GroupRow row : groups()) {
            for (Long balance : balances(row.id()).values()) {
                if (balance > 0) {
                    total += balance;
                }
            }
        }
        return total;
    }

    public Map<Long, String> memberNames(long groupId) {
        Map<Long, String> names = new LinkedHashMap<>();
        for (Member member : members(groupId)) {
            names.put(member.id(), member.name());
        }
        return names;
    }

    private static Map<Long, Long> sharesOf(SQLiteDatabase db, long expenseId) {
        Map<Long, Long> shares = new LinkedHashMap<>();
        try (Cursor cursor = db.query("split_shares", new String[]{"member_id", "share_paise"},
                "expense_id = ?", new String[]{String.valueOf(expenseId)}, null, null,
                "member_id ASC")) {
            while (cursor.moveToNext()) {
                shares.put(cursor.getLong(0), cursor.getLong(1));
            }
        }
        return shares;
    }
}
