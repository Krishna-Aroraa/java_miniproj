package com.krishna.miniproj.ui;

import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.split.SplitMode;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.Member;
import com.krishna.miniproj.data.SplitRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Dialog for adding a shared bill to a group, either split equally or with custom shares. */
public final class BillDialog {

    private static final class Row {
        Member member;
        MaterialCheckBox check;
        EditText amount;
    }

    private BillDialog() {
    }

    public static void show(AppCompatActivity activity, long groupId, Runnable onSaved) {
        SplitRepository repository = new SplitRepository(DbHelper.instance(activity));
        List<Member> members = repository.members(groupId);
        if (members.size() < 2) {
            UiUtils.toast(activity, R.string.add_at_least_two_members);
            return;
        }

        View view = LayoutInflater.from(activity).inflate(R.layout.dialog_split_expense, null);
        TextInputEditText descriptionInput = view.findViewById(R.id.descriptionInput);
        TextInputEditText amountInput = view.findViewById(R.id.amountInput);
        MaterialAutoCompleteTextView paidByInput = view.findViewById(R.id.paidByInput);
        MaterialButtonToggleGroup modeGroup = view.findViewById(R.id.splitModeGroup);
        LinearLayout participantContainer = view.findViewById(R.id.participantContainer);
        TextView shareHint = view.findViewById(R.id.shareHint);

        String[] names = new String[members.size()];
        for (int i = 0; i < members.size(); i++) {
            names[i] = members.get(i).name();
        }
        paidByInput.setAdapter(new ArrayAdapter<>(activity,
                android.R.layout.simple_list_item_1, names));
        paidByInput.setText(names[0], false);
        long[] payerId = {members.get(0).id()};
        paidByInput.setOnItemClickListener((parent, itemView, position, id) ->
                payerId[0] = members.get(position).id());

        List<Row> rows = new ArrayList<>();
        LayoutInflater inflater = LayoutInflater.from(activity);
        for (Member member : members) {
            View rowView = inflater.inflate(R.layout.member_row_split, participantContainer, false);
            rowView.findViewById(R.id.memberAvatar).setBackgroundTintList(
                    ColorStateList.valueOf(UiUtils.avatarColor(member.name())));
            Row row = new Row();
            row.member = member;
            row.check = rowView.findViewById(R.id.memberCheckbox);
            row.amount = rowView.findViewById(R.id.memberAmount);
            row.check.setText(member.name());
            row.check.setChecked(true);
            row.amount.setHint("0");
            participantContainer.addView(rowView);
            rows.add(row);
        }

        Runnable refresh = () -> updateHint(activity, rows, modeGroup, amountInput, shareHint);
        modeGroup.check(R.id.modeEqual);
        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                boolean custom = checkedId == R.id.modeCustom;
                for (Row row : rows) {
                    row.amount.setVisibility(custom ? View.VISIBLE : View.GONE);
                }
                refresh.run();
            }
        });
        amountInput.addTextChangedListener(new SimpleWatcher(refresh));
        for (Row row : rows) {
            row.check.setOnCheckedChangeListener((button, checked) -> refresh.run());
            row.amount.addTextChangedListener(new SimpleWatcher(refresh));
        }
        refresh.run();

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.add_bill)
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(button -> {
                    String description = UiUtils.textOf(descriptionInput);
                    if (description.isEmpty()) {
                        descriptionInput.setError(activity.getString(R.string.bill_description_hint));
                        return;
                    }
                    long amount;
                    try {
                        amount = Money.parse(UiUtils.textOf(amountInput));
                        if (amount <= 0) {
                            throw new IllegalArgumentException(activity.getString(R.string.set_a_valid_amount));
                        }
                    } catch (IllegalArgumentException error) {
                        amountInput.setError(error.getMessage());
                        return;
                    }

                    List<Long> participants = new ArrayList<>();
                    for (Row row : rows) {
                        if (row.check.isChecked()) {
                            participants.add(row.member.id());
                        }
                    }
                    if (participants.isEmpty()) {
                        UiUtils.toast(activity, R.string.select_participants);
                        return;
                    }

                    boolean custom = modeGroup.getCheckedButtonId() == R.id.modeCustom;
                    Map<Long, Long> shares = new LinkedHashMap<>();
                    if (custom) {
                        long sum = 0;
                        for (Row row : rows) {
                            if (!row.check.isChecked()) {
                                continue;
                            }
                            long share;
                            try {
                                share = Money.parse(UiUtils.textOf(row.amount));
                            } catch (IllegalArgumentException error) {
                                row.amount.setError(error.getMessage());
                                return;
                            }
                            shares.put(row.member.id(), share);
                            sum += share;
                        }
                        if (sum != amount) {
                            shareHint.setTextColor(activity.getColor(R.color.negative));
                            shareHint.setText(activity.getString(R.string.amount_must_add_up,
                                    Money.format(amount) + " (now " + Money.format(sum) + ")"));
                            return;
                        }
                    }

                    repository.addExpense(groupId, description, amount, payerId[0],
                            participants, custom ? SplitMode.CUSTOM : SplitMode.EQUAL,
                            shares, LocalDate.now());
                    UiUtils.toast(activity, R.string.bill_added);
                    onSaved.run();
                    dialog.dismiss();
                }));
        dialog.show();
    }

    private static void updateHint(AppCompatActivity activity, List<Row> rows,
                                   MaterialButtonToggleGroup modeGroup,
                                   TextInputEditText amountInput, TextView shareHint) {
        if (modeGroup.getCheckedButtonId() == R.id.modeCustom) {
            long sum = 0;
            boolean valid = true;
            for (Row row : rows) {
                if (!row.check.isChecked()) {
                    continue;
                }
                try {
                    sum += Money.parse(UiUtils.textOf(row.amount));
                } catch (IllegalArgumentException error) {
                    valid = false;
                }
            }
            shareHint.setTextColor(activity.getColor(R.color.text_secondary));
            shareHint.setText(valid
                    ? activity.getString(R.string.custom_total, Money.format(sum),
                    Money.format(parseOrZero(UiUtils.textOf(amountInput))))
                    : activity.getString(R.string.custom_split_hint));
            return;
        }

        int count = 0;
        for (Row row : rows) {
            if (row.check.isChecked()) {
                count++;
            }
        }
        long amount = parseOrZero(UiUtils.textOf(amountInput));
        shareHint.setTextColor(activity.getColor(R.color.text_secondary));
        if (amount > 0 && count > 0) {
            shareHint.setText(activity.getString(R.string.share_preview, Money.format(amount / count)));
        } else {
            shareHint.setText("");
        }
    }

    private static long parseOrZero(String text) {
        try {
            return Money.parse(text);
        } catch (IllegalArgumentException error) {
            return 0L;
        }
    }

    /** Re-runs the preview whenever text changes. */
    private static final class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
        }

        @Override
        public void afterTextChanged(Editable s) {
            onChange.run();
        }
    }
}
