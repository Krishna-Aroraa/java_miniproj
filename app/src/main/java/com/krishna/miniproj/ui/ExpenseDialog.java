package com.krishna.miniproj.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Filter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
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
import java.util.Arrays;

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
        MaterialCardView selectedCategoryBg = view.findViewById(R.id.selectedCategoryBg);
        ImageView selectedCategoryIcon = view.findViewById(R.id.selectedCategoryIcon);
        MaterialButton dateButton = view.findViewById(R.id.dateButton);
        View photoRow = view.findViewById(R.id.photoRow);
        View photoPreviewCard = view.findViewById(R.id.photoPreviewCard);
        ImageView photoPreview = view.findViewById(R.id.photoPreview);
        MaterialButton attachPhotoButton = view.findViewById(R.id.attachPhotoButton);
        MaterialButton removePhotoButton = view.findViewById(R.id.removePhotoButton);

        Category[] categories = Category.values();
        categoryInput.setAdapter(new CategoryAdapter(activity, categories));

        Category[] selectedCategory = {existing == null ? Category.FOOD : existing.category()};
        LocalDate[] selectedDate = {existing == null ? LocalDate.now() : existing.date()};
        String[] selectedPhoto = {existing == null ? "" : existing.photoUri()};

        Runnable refreshCategoryBadge = () -> {
            selectedCategoryBg.setCardBackgroundColor(UiUtils.categoryTintBg(selectedCategory[0]));
            selectedCategoryIcon.setImageResource(UiUtils.categoryImage(selectedCategory[0]));
        };
        categoryInput.setText(selectedCategory[0].label(), false);
        refreshCategoryBadge.run();
        categoryInput.setOnItemClickListener((parent, itemView, position, id) -> {
            selectedCategory[0] = categories[position];
            refreshCategoryBadge.run();
        });
        dateButton.setText(UiUtils.date(selectedDate[0]));

        dateButton.setOnClickListener(button -> pickDate(activity, selectedDate[0], date -> {
            selectedDate[0] = date;
            dateButton.setText(UiUtils.date(date));
        }));

        Runnable refreshPhoto = () -> {
            boolean hasPhoto = !selectedPhoto[0].isEmpty()
                    && UiUtils.loadPhoto(photoPreview, selectedPhoto[0], R.drawable.img_cat_other);
            photoPreviewCard.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
            removePhotoButton.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
            attachPhotoButton.setText(hasPhoto ? R.string.change_photo : R.string.attach_photo);
        };
        refreshPhoto.run();

        if (activity instanceof PhotoPicker.Host) {
            attachPhotoButton.setOnClickListener(button ->
                    ((PhotoPicker.Host) activity).pickPhoto(uri -> {
                        selectedPhoto[0] = uri;
                        refreshPhoto.run();
                    }));
            removePhotoButton.setOnClickListener(button -> {
                selectedPhoto[0] = "";
                refreshPhoto.run();
            });
            photoPreviewCard.setOnClickListener(button ->
                    UiUtils.showPhotoPreview(activity,
                            UiUtils.textOf(titleInput).isEmpty()
                                    ? activity.getString(R.string.photo_attached)
                                    : UiUtils.textOf(titleInput),
                            selectedPhoto[0]));
        } else {
            photoRow.setVisibility(View.GONE);
        }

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
                                selectedDate[0], UiUtils.textOf(noteInput), selectedPhoto[0]);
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

    private static final class CategoryAdapter extends ArrayAdapter<Category> {
        private final Category[] items;
        private final Filter noFilter = new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                results.values = Arrays.asList(items);
                results.count = items.length;
                return results;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                notifyDataSetChanged();
            }

            @Override
            public CharSequence convertResultToString(Object resultValue) {
                return resultValue instanceof Category ? ((Category) resultValue).label() : "";
            }
        };

        CategoryAdapter(Context context, Category[] items) {
            super(context, R.layout.item_category_dropdown, items);
            this.items = items;
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            View row = convertView != null ? convertView : LayoutInflater.from(getContext())
                    .inflate(R.layout.item_category_dropdown, parent, false);
            Category category = items[position];
            MaterialCardView bg = row.findViewById(R.id.dropdownIconBg);
            ImageView icon = row.findViewById(R.id.dropdownIcon);
            TextView label = row.findViewById(R.id.dropdownLabel);
            bg.setCardBackgroundColor(UiUtils.categoryTintBg(category));
            icon.setImageResource(UiUtils.categoryImage(category));
            label.setText(category.label());
            return row;
        }

        @NonNull
        @Override
        public Filter getFilter() {
            return noFilter;
        }
    }
}
