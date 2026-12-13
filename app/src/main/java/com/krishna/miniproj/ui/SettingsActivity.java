package com.krishna.miniproj.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MessSettings;
import com.krishna.miniproj.data.AppPrefs;
import com.krishna.miniproj.data.DbHelper;

/** Budget, student name, mess rates and the "clear all data" action. */
public class SettingsActivity extends AppCompatActivity {

    private AppPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = new AppPrefs(this);
        UiUtils.setBackNavigation(this, (MaterialToolbar) findViewById(R.id.toolbar));

        findViewById(R.id.saveButton).setOnClickListener(view -> save());
        findViewById(R.id.clearButton).setOnClickListener(view -> confirmClear());
        load();
    }

    private void load() {
        TextInputEditText budgetInput = findViewById(R.id.budgetInput);
        TextInputEditText nameInput = findViewById(R.id.nameInput);
        TextInputEditText feeInput = findViewById(R.id.messFeeInput);
        TextInputEditText mealInput = findViewById(R.id.messMealInput);

        long budget = prefs.budgetPaise();
        budgetInput.setText(budget > 0 ? Money.formatPlain(budget) : "");
        nameInput.setText(prefs.studentName());

        MessSettings settings = prefs.messSettings();
        feeInput.setText(settings.monthlyFeePaise() > 0
                ? Money.formatPlain(settings.monthlyFeePaise()) : "");
        mealInput.setText(Money.formatPlain(settings.perMealPaise()));
    }

    private void save() {
        TextInputEditText budgetInput = findViewById(R.id.budgetInput);
        TextInputEditText nameInput = findViewById(R.id.nameInput);
        TextInputEditText feeInput = findViewById(R.id.messFeeInput);
        TextInputEditText mealInput = findViewById(R.id.messMealInput);

        try {
            String budgetText = UiUtils.textOf(budgetInput);
            if (budgetText.isEmpty()) {
                prefs.clearBudget();
            } else {
                prefs.setBudgetPaise(Money.parse(budgetText));
            }

            prefs.setStudentName(UiUtils.textOf(nameInput));

            String feeText = UiUtils.textOf(feeInput);
            long fee = feeText.isEmpty() ? 0L : Money.parse(feeText);
            String mealText = UiUtils.textOf(mealInput);
            long perMeal = mealText.isEmpty() ? 0L : Money.parse(mealText);
            prefs.setMessSettings(new MessSettings(fee, perMeal));

            UiUtils.toast(this, R.string.settings_saved);
            finish();
        } catch (IllegalArgumentException error) {
            UiUtils.toast(this, error.getMessage());
        }
    }

    private void confirmClear() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.data_reset_title)
                .setMessage(R.string.data_reset_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    DbHelper.instance(this).clearAll();
                    prefs.clearAll();
                    UiUtils.toast(this, R.string.data_cleared);
                    load();
                })
                .show();
    }
}
