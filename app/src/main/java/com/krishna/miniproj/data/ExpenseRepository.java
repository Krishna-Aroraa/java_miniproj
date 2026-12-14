package com.krishna.miniproj.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Expense;
import com.krishna.miniproj.core.ExpenseSummary;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** CRUD for personal expenses. */
public class ExpenseRepository {

    private static final String TABLE = "expenses";

    private final DbHelper helper;

    public ExpenseRepository(DbHelper helper) {
        this.helper = helper;
    }

    public long add(Expense expense) {
        SQLiteDatabase db = helper.getWritableDatabase();
        long id = db.insertOrThrow(TABLE, null, valuesOf(expense));
        if (id <= 0) {
            throw new IllegalStateException("Could not save the expense");
        }
        return id;
    }

    public void update(Expense expense) {
        if (expense.id() <= 0) {
            throw new IllegalArgumentException("Only saved expenses can be updated");
        }
        SQLiteDatabase db = helper.getWritableDatabase();
        int rows = db.update(TABLE, valuesOf(expense), "_id = ?",
                new String[]{String.valueOf(expense.id())});
        if (rows == 0) {
            throw new IllegalStateException("Expense not found");
        }
    }

    public void delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(TABLE, "_id = ?", new String[]{String.valueOf(id)});
    }

    public List<Expense> all() {
        return read(null, null);
    }

    public List<Expense> forMonth(YearMonth month) {
        String start = month.atDay(1).toString();
        String end = month.atEndOfMonth().toString();
        return read("expense_date BETWEEN ? AND ?", new String[]{start, end});
    }

    public long totalForMonth(YearMonth month) {
        return ExpenseSummary.total(forMonth(month));
    }

    public List<Expense> recent(int limit) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Expense> expenses = new ArrayList<>();
        try (Cursor cursor = db.query(TABLE, null, null, null, null, null,
                "expense_date DESC, _id DESC", String.valueOf(limit))) {
            while (cursor.moveToNext()) {
                expenses.add(map(cursor));
            }
        }
        return expenses;
    }

    private List<Expense> read(String selection, String[] args) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<Expense> expenses = new ArrayList<>();
        try (Cursor cursor = db.query(TABLE, null, selection, args, null, null,
                "expense_date DESC, _id DESC")) {
            while (cursor.moveToNext()) {
                expenses.add(map(cursor));
            }
        }
        return expenses;
    }

    private static ContentValues valuesOf(Expense expense) {
        ContentValues values = new ContentValues();
        values.put("title", expense.title());
        values.put("category", expense.category().name());
        values.put("amount_paise", expense.amountPaise());
        values.put("expense_date", expense.date().toString());
        values.put("note", expense.note());
        values.put("photo_uri", expense.photoUri());
        return values;
    }

    private static Expense map(Cursor cursor) {
        int photoIndex = cursor.getColumnIndex("photo_uri");
        String photoUri = photoIndex >= 0 ? cursor.getString(photoIndex) : "";
        return new Expense(
                cursor.getLong(cursor.getColumnIndexOrThrow("_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("title")),
                Category.fromName(cursor.getString(cursor.getColumnIndexOrThrow("category"))),
                cursor.getLong(cursor.getColumnIndexOrThrow("amount_paise")),
                LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("expense_date"))),
                cursor.getString(cursor.getColumnIndexOrThrow("note")),
                photoUri);
    }
}
