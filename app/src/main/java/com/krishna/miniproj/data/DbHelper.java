package com.krishna.miniproj.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Owns the SQLite database. All money columns store paise and all dates store
 * ISO-8601 strings ("2026-02-14"), which sort correctly in SQLite.
 */
public class DbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "campus_wallet.db";
    private static final int DB_VERSION = 2;

    private static DbHelper instance;

    public static synchronized DbHelper instance(Context context) {
        if (instance == null) {
            instance = new DbHelper(context.getApplicationContext());
        }
        return instance;
    }

    /** Drops the cached helper (used by tests so each one starts from a clean database). */
    public static synchronized void resetInstance() {
        if (instance != null) {
            instance.close();
            instance = null;
        }
    }

    public DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE expenses ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "title TEXT NOT NULL,"
                + "category TEXT NOT NULL,"
                + "amount_paise INTEGER NOT NULL,"
                + "expense_date TEXT NOT NULL,"
                + "note TEXT NOT NULL DEFAULT '',"
                + "photo_uri TEXT NOT NULL DEFAULT '')");

        db.execSQL("CREATE TABLE meals ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "meal_date TEXT NOT NULL,"
                + "meal_type TEXT NOT NULL,"
                + "UNIQUE(meal_date, meal_type))");

        db.execSQL("CREATE TABLE mess_months ("
                + "month TEXT PRIMARY KEY,"
                + "extras_paise INTEGER NOT NULL DEFAULT 0,"
                + "paid_paise INTEGER NOT NULL DEFAULT 0)");

        db.execSQL("CREATE TABLE groups ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "created_at TEXT NOT NULL)");

        db.execSQL("CREATE TABLE members ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "group_id INTEGER NOT NULL,"
                + "name TEXT NOT NULL,"
                + "FOREIGN KEY(group_id) REFERENCES groups(_id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE split_expenses ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "group_id INTEGER NOT NULL,"
                + "description TEXT NOT NULL,"
                + "amount_paise INTEGER NOT NULL,"
                + "paid_by INTEGER NOT NULL,"
                + "split_mode TEXT NOT NULL,"
                + "expense_date TEXT NOT NULL,"
                + "FOREIGN KEY(group_id) REFERENCES groups(_id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE split_shares ("
                + "expense_id INTEGER NOT NULL,"
                + "member_id INTEGER NOT NULL,"
                + "share_paise INTEGER NOT NULL,"
                + "PRIMARY KEY(expense_id, member_id),"
                + "FOREIGN KEY(expense_id) REFERENCES split_expenses(_id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE settlements ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "group_id INTEGER NOT NULL,"
                + "from_member INTEGER NOT NULL,"
                + "to_member INTEGER NOT NULL,"
                + "amount_paise INTEGER NOT NULL,"
                + "paid_on TEXT NOT NULL,"
                + "FOREIGN KEY(group_id) REFERENCES groups(_id) ON DELETE CASCADE)");

        db.execSQL("CREATE INDEX idx_expenses_date ON expenses(expense_date)");
        db.execSQL("CREATE INDEX idx_shares_member ON split_shares(member_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE expenses ADD COLUMN photo_uri TEXT NOT NULL DEFAULT ''");
        }
    }

    /** Deletes every row but keeps the schema (used by Settings > Clear all data). */
    public void clearAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (String table : new String[]{"split_shares", "settlements", "split_expenses", "members",
                    "groups", "meals", "mess_months", "expenses"}) {
                db.delete(table, null, null);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
