package com.krishna.miniproj.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MessSettings;

/** Small key/value store for the monthly budget and the mess rates. */
public class AppPrefs {

    private static final String FILE = "campus_wallet_prefs";
    private static final String KEY_BUDGET = "budget_paise";
    private static final String KEY_MESS_FEE = "mess_monthly_fee";
    private static final String KEY_MESS_MEAL = "mess_per_meal";
    private static final String KEY_NAME = "student_name";

    private static final long DEFAULT_MESS_FEE = 0L;
    private static final long DEFAULT_MESS_MEAL = Money.ofRupees(50);

    private final SharedPreferences prefs;

    public AppPrefs(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Monthly budget in paise, or -1 when the student has not set one. */
    public long budgetPaise() {
        return prefs.getLong(KEY_BUDGET, -1L);
    }

    public void setBudgetPaise(long budgetPaise) {
        prefs.edit().putLong(KEY_BUDGET, budgetPaise).apply();
    }

    public void clearBudget() {
        prefs.edit().remove(KEY_BUDGET).apply();
    }

    public MessSettings messSettings() {
        long fee = prefs.getLong(KEY_MESS_FEE, DEFAULT_MESS_FEE);
        long perMeal = prefs.getLong(KEY_MESS_MEAL, DEFAULT_MESS_MEAL);
        if (fee == 0 && perMeal == 0) {
            perMeal = DEFAULT_MESS_MEAL;
        }
        return new MessSettings(fee, perMeal);
    }

    public void setMessSettings(MessSettings settings) {
        prefs.edit()
                .putLong(KEY_MESS_FEE, settings.monthlyFeePaise())
                .putLong(KEY_MESS_MEAL, settings.perMealPaise())
                .apply();
    }

    public String studentName() {
        return prefs.getString(KEY_NAME, "");
    }

    public void setStudentName(String name) {
        prefs.edit().putString(KEY_NAME, name == null ? "" : name.trim()).apply();
    }

    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
