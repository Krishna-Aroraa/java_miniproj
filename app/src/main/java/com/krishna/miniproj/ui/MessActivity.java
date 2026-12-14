package com.krishna.miniproj.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MealType;
import com.krishna.miniproj.core.mess.MessBill;
import com.krishna.miniproj.core.mess.MessCalculator;
import com.krishna.miniproj.core.mess.MessSettings;
import com.krishna.miniproj.data.AppPrefs;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.MessRepository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

/** Mess bill for the month plus a daily meal log. */
public class MessActivity extends AppCompatActivity {

    private YearMonth month = YearMonth.now();
    private MessRepository repository;
    private AppPrefs prefs;
    private boolean binding;

    private MaterialCheckBox breakfast;
    private MaterialCheckBox lunch;
    private MaterialCheckBox dinner;
    private View breakfastCard;
    private View lunchCard;
    private View dinnerCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mess);

        repository = new MessRepository(DbHelper.instance(this));
        prefs = new AppPrefs(this);

        UiUtils.setBackNavigation(this, (MaterialToolbar) findViewById(R.id.toolbar));

        findViewById(R.id.prevMonth).setOnClickListener(view -> {
            month = month.minusMonths(1);
            load();
        });
        findViewById(R.id.nextMonth).setOnClickListener(view -> {
            month = month.plusMonths(1);
            load();
        });

        breakfast = findViewById(R.id.mealBreakfast);
        lunch = findViewById(R.id.mealLunch);
        dinner = findViewById(R.id.mealDinner);
        breakfastCard = findViewById(R.id.breakfastCard);
        lunchCard = findViewById(R.id.lunchCard);
        dinnerCard = findViewById(R.id.dinnerCard);

        breakfast.setOnCheckedChangeListener((button, checked) -> toggle(MealType.BREAKFAST, checked));
        lunch.setOnCheckedChangeListener((button, checked) -> toggle(MealType.LUNCH, checked));
        dinner.setOnCheckedChangeListener((button, checked) -> toggle(MealType.DINNER, checked));
        breakfastCard.setOnClickListener(view -> breakfast.toggle());
        lunchCard.setOnClickListener(view -> lunch.toggle());
        dinnerCard.setOnClickListener(view -> dinner.toggle());

        findViewById(R.id.addExtra).setOnClickListener(view ->
                UiUtils.promptAmount(this, getString(R.string.extra_charge_title), 0, paise -> {
                    repository.addExtrasPaise(month, paise);
                    UiUtils.toast(this, R.string.settings_saved);
                    load();
                }));

        findViewById(R.id.addPayment).setOnClickListener(view ->
                UiUtils.promptAmount(this, getString(R.string.payment_title), 0, paise -> {
                    repository.addPaymentPaise(month, paise);
                    UiUtils.toast(this, R.string.settings_saved);
                    load();
                }));

        findViewById(R.id.messSettings).setOnClickListener(view -> showSettings());

        ((TextView) findViewById(R.id.todayLabel)).setText(UiUtils.dayDate(LocalDate.now()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void toggle(MealType type, boolean checked) {
        if (binding) {
            return;
        }
        repository.toggleMeal(LocalDate.now(), type);
        load();
    }

    private void load() {
        ((TextView) findViewById(R.id.monthLabel)).setText(UiUtils.month(month));
        MessSettings settings = prefs.messSettings();
        MessBill bill = repository.billFor(month, settings);

        ((TextView) findViewById(R.id.feeValue)).setText(Money.format(bill.monthlyFeePaise()));
        ((TextView) findViewById(R.id.mealsLabel)).setText(
                getString(R.string.mess_meals_row, bill.mealCount(), Money.format(settings.perMealPaise())));
        ((TextView) findViewById(R.id.mealsValue)).setText(Money.format(bill.mealCostPaise()));
        ((TextView) findViewById(R.id.extrasValue)).setText(Money.format(bill.extraChargesPaise()));
        ((TextView) findViewById(R.id.totalValue)).setText(Money.format(bill.totalPaise()));
        ((TextView) findViewById(R.id.paidValue)).setText(Money.format(bill.paidPaise()));

        TextView due = findViewById(R.id.dueValue);
        due.setText(Money.format(bill.balanceDuePaise()));
        due.setTextColor(getColor(bill.balanceDuePaise() > 0 ? R.color.negative : R.color.positive));

        binding = true;
        LocalDate today = LocalDate.now();
        boolean hasBreakfast = repository.hasMeal(today, MealType.BREAKFAST);
        boolean hasLunch = repository.hasMeal(today, MealType.LUNCH);
        boolean hasDinner = repository.hasMeal(today, MealType.DINNER);
        breakfast.setChecked(hasBreakfast);
        lunch.setChecked(hasLunch);
        dinner.setChecked(hasDinner);
        breakfastCard.setBackgroundResource(hasBreakfast ? R.drawable.bg_meal_card_selected : R.drawable.bg_meal_card);
        lunchCard.setBackgroundResource(hasLunch ? R.drawable.bg_meal_card_selected : R.drawable.bg_meal_card);
        dinnerCard.setBackgroundResource(hasDinner ? R.drawable.bg_meal_card_selected : R.drawable.bg_meal_card);
        binding = false;

        Map<MealType, Integer> counts = MessCalculator.mealsByType(repository.mealsFor(month), month);
        ((TextView) findViewById(R.id.mealCounts)).setText(getString(R.string.meal_counts,
                counts.get(MealType.BREAKFAST), counts.get(MealType.LUNCH), counts.get(MealType.DINNER)));
    }

    private void showSettings() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_mess_settings, null);
        TextInputEditText feeInput = view.findViewById(R.id.feeInput);
        TextInputEditText mealInput = view.findViewById(R.id.perMealInput);
        MessSettings current = prefs.messSettings();
        if (current.monthlyFeePaise() > 0) {
            feeInput.setText(Money.formatPlain(current.monthlyFeePaise()));
        }
        mealInput.setText(Money.formatPlain(current.perMealPaise()));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.mess_settings)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    try {
                        long fee = Money.parse("0".equals(UiUtils.textOf(feeInput)) || UiUtils.textOf(feeInput).isEmpty()
                                ? "0" : UiUtils.textOf(feeInput));
                        long perMeal = UiUtils.textOf(mealInput).isEmpty()
                                ? 0L : Money.parse(UiUtils.textOf(mealInput));
                        prefs.setMessSettings(new MessSettings(fee, perMeal));
                        UiUtils.toast(this, R.string.settings_saved);
                        dialog.dismiss();
                        load();
                    } catch (IllegalArgumentException error) {
                        UiUtils.toast(this, error.getMessage());
                    }
                }));
        dialog.show();
    }
}
