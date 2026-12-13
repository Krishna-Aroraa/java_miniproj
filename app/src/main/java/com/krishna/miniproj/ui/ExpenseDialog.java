package com.krishna.miniproj.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Expense;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.ExpenseRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Add/edit expense dialog used by the dashboard and the expense list. */
public final class ExpenseDialog {

    private ExpenseDialog() {
    }

    public static void show(AppCompatActivity activity, Expense existing, Runnable onSaved) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_expense, null);
        TextInputEditText titleInput = view.findViewById(R.id.titleInput);
        TextInputEditText amountInput = view.findViewById(R.id.amountInput);
        TextInputEditText noteInput = view.findViewById(R.id.noteInput);
        MaterialAutoCompleteTextView categoryInput = view.findViewById(R.id.categoryInput);
        MaterialButton dateButton = view.findViewById(R.id.dateButton);

        Category[] categories = Category.values();
        String[] labels = new String[categories.length];
        for (int i = 0; i < categories.length; i++) {
            labels[i] = categories[i].label();
        }
        categoryInput.setAdapter(new ArrayAdapter<>(activity,
                android.R.layout.simple_list_item_1, labels));

        Category[] selectedCategory = {existing == null ? Category.FOOD : existing.category()};
        LocalDate[] selectedDate = {existing == null ? LocalDate.now() : existing.date()};

        categoryInput.setText(selectedCategory[0].label(), false);
        categoryInput.setOnItemClickListener((parent, itemView, position, id) ->
                selectedCategory[0] = categories[position]);
        dateButton.setText(UiUtils.date(selectedDate[0]));

        dateButton.setOnClickListener(button -> pickDate(activity, selectedDate[0], date -> {
            selectedDate[0] = date;
            dateButton.setText(UiUtils.date(date));
        }));

        if (existing != null) {
            titleInput.setText(existing.title());
            amountInput.setText(Money.formatPlain(existing.amountPaise()));
            noteInput.setText(existing.note());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(existing == null ? R.string.add_expense : R.string.edit_expense)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    try {
                        long amount = Money.parse(UiUtils.textOf(amountInput));
                        Expense draft = new Expense(existing == null ? 0L : existing.id(),
                                UiUtils.textOf(titleInput), selectedCategory[0], amount,
                                selectedDate[0], UiUtils.textOf(noteInput));
                        ExpenseRepository repository = new ExpenseRepository(DbHelper.instance(activity));
                        if (existing == null) {
                            repository.add(draft);
                        } else {
                            repository.update(draft);
                        }
                        UiUtils.toast(activity, R.string.expense_saved);
                        onSaved.run();
                        dialog.dismiss();
                    } catch (IllegalArgumentException error) {
                        UiUtils.toast(activity, error.getMessage());
                    }
                }));
        dialog.show();
    }

    public static void pickDate(AppCompatActivity activity, LocalDate initial,
                                java.util.function.Consumer<LocalDate> onPicked) {
        long selection = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.date)
                .setSelection(selection)
                .build();
        picker.addOnPositiveButtonClickListener(value -> onPicked.accept(
                Instant.ofEpochMilli(value).atZone(ZoneOffset.UTC).toLocalDate()));
        picker.show(activity.getSupportFragmentManager(), "date_picker");
    }
}
