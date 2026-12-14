package com.krishna.miniproj.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Money;

import java.io.InputStream;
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

    public static int categoryTintBg(Category category) {
        switch (category) {
            case FOOD:
                return 0xFFFFF7ED;
            case MESS:
                return 0xFFFEF3C7;
            case TRAVEL:
                return 0xFFE0F2FE;
            case STATIONERY:
                return 0xFFF3E8FF;
            case RECHARGE:
                return 0xFFD1FAE5;
            case RENT:
                return 0xFFFEE2E2;
            case FUN:
                return 0xFFFCE7F3;
            default:
                return 0xFFF1F5F9;
        }
    }

    @DrawableRes
    public static int categoryImage(Category category) {
        switch (category) {
            case FOOD:
                return R.drawable.img_cat_food;
            case MESS:
                return R.drawable.img_cat_mess;
            case TRAVEL:
                return R.drawable.img_cat_travel;
            case STATIONERY:
                return R.drawable.img_cat_stationery;
            case RECHARGE:
                return R.drawable.img_cat_recharge;
            case RENT:
                return R.drawable.img_cat_rent;
            case FUN:
                return R.drawable.img_cat_fun;
            default:
                return R.drawable.img_cat_other;
        }
    }

    @DrawableRes
    public static int expenseImage(String title, Category category) {
        int matched = matchItemDrawable(title);
        return matched != 0 ? matched : categoryImage(category);
    }

    @DrawableRes
    public static int billImage(String description) {
        int matched = matchItemDrawable(description);
        if (matched != 0) {
            return matched;
        }
        String lower = description == null ? "" : description.toLowerCase(Locale.ENGLISH);
        if (containsAny(lower, "food", "lunch", "dinner", "pizza", "burger", "biryani", "snack", "meal", "mess")) {
            return R.drawable.img_cat_food;
        }
        if (containsAny(lower, "rent", "room", "flat", "wifi", "electric", "water", "bill")) {
            return R.drawable.img_cat_rent;
        }
        if (containsAny(lower, "movie", "ticket", "game", "party", "trip")) {
            return R.drawable.img_cat_fun;
        }
        if (containsAny(lower, "recharge", "mobile", "data")) {
            return R.drawable.img_cat_recharge;
        }
        return R.drawable.img_item_bill;
    }

    @DrawableRes
    public static int groupImage(String groupName) {
        String lower = groupName == null ? "" : groupName.toLowerCase(Locale.ENGLISH);
        if (containsAny(lower, "trip", "goa", "tour", "trek", "camp", "travel", "manali", "ooty")) {
            return R.drawable.img_group_trip;
        }
        if (containsAny(lower, "hostel", "flat", "room", "pg", "dorm", "block", "bhawan")) {
            return R.drawable.img_group_hostel;
        }
        return R.drawable.img_group_friends;
    }

    public static int avatarColor(String name) {
        int[] palette = {
                0xFF4F46E5, 0xFF0F766E, 0xFFEA580C,
                0xFF7C3AED, 0xFFDB2777, 0xFF0284C7
        };
        int hash = name == null ? 0 : Math.abs(name.toLowerCase(Locale.ENGLISH).hashCode());
        return palette[hash % palette.length];
    }

    public static boolean loadPhoto(ImageView view, String uriString, @DrawableRes int fallbackDrawable) {
        if (uriString != null && !uriString.trim().isEmpty()) {
            try {
                Bitmap bitmap = decodeScaledBitmap(view.getContext(), Uri.parse(uriString), 320);
                if (bitmap != null) {
                    view.setImageBitmap(bitmap);
                    return true;
                }
            } catch (Exception ignored) {
                // Fall back to the item illustration if the photo is unavailable.
            }
        }
        view.setImageResource(fallbackDrawable);
        return false;
    }

    public static void showPhotoPreview(Context context, String title, String uriString) {
        if (uriString == null || uriString.trim().isEmpty()) {
            return;
        }
        ImageView preview = new ImageView(context);
        preview.setAdjustViewBounds(true);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = (int) (16 * context.getResources().getDisplayMetrics().density);
        preview.setPadding(pad, pad, pad, 0);
        preview.setContentDescription(context.getString(R.string.photo_preview_desc));
        try {
            Bitmap bitmap = decodeScaledBitmap(context, Uri.parse(uriString), 1024);
            if (bitmap == null) {
                return;
            }
            preview.setImageBitmap(bitmap);
        } catch (Exception error) {
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(preview)
                .setPositiveButton(R.string.close, null)
                .show();
    }

    @DrawableRes
    private static int matchItemDrawable(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ENGLISH);
        if (containsAny(lower, "chai", "tea", "coffee", "cafe", "espresso", "latte")) {
            return R.drawable.img_item_coffee;
        }
        if (containsAny(lower, "grocer", "milk", "fruit", "veg", "mart", "ration", "bread", "egg")) {
            return R.drawable.img_item_groceries;
        }
        if (containsAny(lower, "cab", "uber", "ola", "taxi", "petrol", "fuel", "diesel", "auto")) {
            return R.drawable.img_item_cab;
        }
        if (containsAny(lower, "book", "notebook", "xerox", "print", "notes", "pen", "stationery")) {
            return R.drawable.img_item_books;
        }
        return 0;
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private static Bitmap decodeScaledBitmap(Context context, Uri uri, int maxDim) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream first = context.getContentResolver().openInputStream(uri)) {
            if (first == null) {
                return null;
            }
            BitmapFactory.decodeStream(first, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null;
        }
        int sample = 1;
        while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options decode = new BitmapFactory.Options();
        decode.inSampleSize = sample;
        try (InputStream second = context.getContentResolver().openInputStream(uri)) {
            if (second == null) {
                return null;
            }
            return BitmapFactory.decodeStream(second, null, decode);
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
