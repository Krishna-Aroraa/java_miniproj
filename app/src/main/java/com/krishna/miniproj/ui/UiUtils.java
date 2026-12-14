package com.krishna.miniproj.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Money;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small helpers shared by all screens. */
public final class UiUtils {

    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_DATE = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FULL = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    public interface AmountListener {
        void onAmount(long paise);
    }

    public interface TextListener {
        void onText(String text);
    }

    private UiUtils() {
    }

    public static String month(YearMonth month) {
        return month.format(MONTH);
    }

    public static String shortDate(LocalDate date) {
        return date.format(SHORT_DATE);
    }

    public static String dayDate(LocalDate date) {
        return date.format(DAY_DATE);
    }

    public static String date(LocalDate date) {
        return date.format(DATE_FULL);
    }

    public static void toast(Context context, String message) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
    }

    public static void toast(Context context, int messageRes) {
        toast(context, context.getString(messageRes));
    }

    public static int categoryColor(Category category) {
        switch (category) {
            case FOOD:
                return 0xFFF97316;
            case MESS:
                return 0xFFB45309;
            case TRAVEL:
                return 0xFF0EA5E9;
            case STATIONERY:
                return 0xFF8B5CF6;
            case RECHARGE:
                return 0xFF10B981;
            case RENT:
                return 0xFFEF4444;
            case FUN:
                return 0xFFEC4899;
            default:
                return 0xFF6B7280;
        }
    }

    public static void setBackNavigation(AppCompatActivity activity, MaterialToolbar toolbar) {
        toolbar.setNavigationOnClickListener(view -> activity.finish());
    }

    /** Asks for a rupee amount and only accepts values above zero. */
    public static void promptAmount(AppCompatActivity activity, String title, long initialPaise,
                                    AmountListener listener) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_amount, null);
        TextInputEditText input = view.findViewById(R.id.amountInput);
        if (initialPaise > 0) {
            input.setText(Money.formatPlain(initialPaise));
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    try {
                        long paise = Money.parse(textOf(input));
                        if (paise <= 0) {
                            throw new IllegalArgumentException(activity.getString(R.string.set_a_valid_amount));
                        }
                        listener.onAmount(paise);
                        dialog.dismiss();
                    } catch (IllegalArgumentException error) {
                        input.setError(error.getMessage());
                        input.requestFocus();
                    }
                }));
        dialog.show();
    }

    /** Asks for a single line of text, for example a group or member name. */
    public static void promptText(AppCompatActivity activity, String title, String hint,
                                  String initial, TextListener listener) {
        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_text, null);
        TextInputEditText input = view.findViewById(R.id.textInput);
        TextInputLayout layout = view.findViewById(R.id.textInputLayout);
        if (hint != null) {
            layout.setHint(hint);
        }
        if (initial != null) {
            input.setText(initial);
            input.setSelection(initial.length());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String value = textOf(input);
                    if (value.isEmpty()) {
                        input.setError(activity.getString(R.string.enter_a_name));
                        input.requestFocus();
                        return;
                    }
                    listener.onText(value);
                    dialog.dismiss();
                }));
        dialog.show();
    }

    public static void confirm(Context context, String title, String message, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> onConfirm.run())
                .show();
    }

    public static String textOf(TextView view) {
        return view.getText() == null ? "" : view.getText().toString().trim();
    }

    public static void setValue(TextView view, long paise) {
        view.setText(Money.format(paise));
    }
}
