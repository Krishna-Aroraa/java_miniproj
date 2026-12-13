package com.krishna.miniproj.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.krishna.miniproj.core.mess.MealEntry;
import com.krishna.miniproj.core.mess.MealType;
import com.krishna.miniproj.core.mess.MessBill;
import com.krishna.miniproj.core.mess.MessCalculator;
import com.krishna.miniproj.core.mess.MessSettings;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Meal attendance and the per-month mess bill. */
public class MessRepository {

    private static final String MEALS = "meals";
    private static final String MONTHS = "mess_months";

    private final DbHelper helper;

    public MessRepository(DbHelper helper) {
        this.helper = helper;
    }

    public boolean hasMeal(LocalDate date, MealType type) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT 1 FROM " + MEALS + " WHERE meal_date = ? AND meal_type = ? LIMIT 1",
                new String[]{date.toString(), type.name()})) {
            return cursor.moveToFirst();
        }
    }

    /** Adds the meal if missing, removes it if already there. Returns the new state. */
    public boolean toggleMeal(LocalDate date, MealType type) {
        SQLiteDatabase db = helper.getWritableDatabase();
        if (hasMeal(date, type)) {
            db.delete(MEALS, "meal_date = ? AND meal_type = ?",
                    new String[]{date.toString(), type.name()});
            return false;
        }
        ContentValues values = new ContentValues();
        values.put("meal_date", date.toString());
        values.put("meal_type", type.name());
        db.insertWithOnConflict(MEALS, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        return true;
    }

    public List<MealEntry> mealsFor(YearMonth month) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<MealEntry> meals = new ArrayList<>();
        try (Cursor cursor = db.query(MEALS, null, "meal_date BETWEEN ? AND ?",
                new String[]{month.atDay(1).toString(), month.atEndOfMonth().toString()},
                null, null, "meal_date ASC, _id ASC")) {
            while (cursor.moveToNext()) {
                meals.add(new MealEntry(
                        cursor.getLong(cursor.getColumnIndexOrThrow("_id")),
                        LocalDate.parse(cursor.getString(cursor.getColumnIndexOrThrow("meal_date"))),
                        MealType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow("meal_type")))));
            }
        }
        return meals;
    }

    public long extrasPaise(YearMonth month) {
        return readAmount(month, "extras_paise");
    }

    public long paidPaise(YearMonth month) {
        return readAmount(month, "paid_paise");
    }

    public void addExtrasPaise(YearMonth month, long amountPaise) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        addToMonth(month, "extras_paise", amountPaise);
    }

    public void addPaymentPaise(YearMonth month, long amountPaise) {
        if (amountPaise <= 0) {
            throw new IllegalArgumentException("Amount must be more than zero");
        }
        addToMonth(month, "paid_paise", amountPaise);
    }

    public MessBill billFor(YearMonth month, MessSettings settings) {
        return MessCalculator.billFor(month, settings, mealsFor(month),
                extrasPaise(month), paidPaise(month));
    }

    /** Total pending mess balance across every month that has any activity. */
    public long pendingTotalPaise(MessSettings settings) {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<YearMonth> months = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT month FROM " + MONTHS
                        + " UNION SELECT substr(meal_date, 1, 7) FROM " + MEALS
                        + " ORDER BY 1 ASC", null)) {
            while (cursor.moveToNext()) {
                months.add(YearMonth.parse(cursor.getString(0)));
            }
        }
        long pending = 0;
        for (YearMonth month : months) {
            pending += billFor(month, settings).balanceDuePaise();
        }
        return pending;
    }

    private void addToMonth(YearMonth month, String column, long amountPaise) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.execSQL("INSERT OR IGNORE INTO " + MONTHS + " (month) VALUES (?)",
                    new Object[]{month.toString()});
            db.execSQL("UPDATE " + MONTHS + " SET " + column + " = " + column + " + ? WHERE month = ?",
                    new Object[]{amountPaise, month.toString()});
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private long readAmount(YearMonth month, String column) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT " + column + " FROM " + MONTHS + " WHERE month = ?",
                new String[]{month.toString()})) {
            return cursor.moveToFirst() ? cursor.getLong(0) : 0L;
        }
    }
}
