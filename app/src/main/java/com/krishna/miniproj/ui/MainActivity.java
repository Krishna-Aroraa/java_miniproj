package com.krishna.miniproj.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Budget;
import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Expense;
import com.krishna.miniproj.core.ExpenseSummary;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MessBill;
import com.krishna.miniproj.core.mess.MessSettings;
import com.krishna.miniproj.data.AppPrefs;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.ExpenseRepository;
import com.krishna.miniproj.data.MessRepository;
import com.krishna.miniproj.data.SplitRepository;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Dashboard: this month's spending, budget, mess due and pending group dues. */
public class MainActivity extends AppCompatActivity implements ExpenseAdapter.Listener, PhotoPicker.Host {

    private final YearMonth month = YearMonth.now();

    private ExpenseRepository expenseRepository;
    private MessRepository messRepository;
    private SplitRepository splitRepository;
    private AppPrefs prefs;
    private ExpenseAdapter recentAdapter;
    private PhotoPicker photoPicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        photoPicker = new PhotoPicker(this);

        DbHelper helper = DbHelper.instance(this);
        expenseRepository = new ExpenseRepository(helper);
        messRepository = new MessRepository(helper);
        splitRepository = new SplitRepository(helper);
        prefs = new AppPrefs(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_settings) {
                startActivity(new Intent(this, SettingsActivity.class));
                return true;
            }
            return false;
        });

        recentAdapter = new ExpenseAdapter(this);
        recentAdapter.setShowDelete(false);
        RecyclerView recentList = findViewById(R.id.recentList);
        recentList.setLayoutManager(new LinearLayoutManager(this));
        recentList.setAdapter(recentAdapter);

        findViewById(R.id.addExpense).setOnClickListener(view ->
                ExpenseDialog.show(this, null, this::load));
        findViewById(R.id.viewAll).setOnClickListener(view ->
                startActivity(new Intent(this, ExpensesActivity.class)));
        findViewById(R.id.messCard).setOnClickListener(view ->
                startActivity(new Intent(this, MessActivity.class)));
        findViewById(R.id.splitCard).setOnClickListener(view ->
                startActivity(new Intent(this, SplitActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        ((TextView) findViewById(R.id.monthLabel)).setText(UiUtils.month(month));
        String name = prefs.studentName();
        TextView greeting = findViewById(R.id.greeting);
        if (name == null || name.isEmpty() || "Me".equalsIgnoreCase(name)) {
            greeting.setText(R.string.greeting_anonymous);
        } else {
            greeting.setText(getString(R.string.greeting, name));
        }
        long spent = expenseRepository.totalForMonth(month);
        ((TextView) findViewById(R.id.spentAmount)).setText(Money.format(spent));
        bindBudget(spent);
        bindMess();
        bindSplit();
        bindCategories();
        bindRecent();
    }

    private void bindBudget(long spent) {
        TextView caption = findViewById(R.id.budgetCaption);
        LinearProgressIndicator progress = findViewById(R.id.budgetProgress);
        long limit = prefs.budgetPaise();
        if (limit <= 0) {
            caption.setText(R.string.no_budget_set);
            caption.setTextColor(0xFFE7E3FF);
            progress.setVisibility(View.GONE);
            return;
        }
        Budget budget = new Budget(limit);
        progress.setVisibility(View.VISIBLE);
        progress.setProgressCompat(budget.usedPercent(spent), true);
        if (budget.isWithinLimit(spent)) {
            caption.setTextColor(0xFFE7E3FF);
            caption.setText(getString(R.string.budget_progress,
                    Money.format(spent), Money.format(limit)));
            progress.setIndicatorColor(getColor(R.color.white));
        } else {
            caption.setTextColor(0xFFFECACA);
            caption.setText(getString(R.string.over_budget, Money.format(budget.overspentPaise(spent))));
            progress.setIndicatorColor(getColor(R.color.negative));
        }
    }

    private void bindMess() {
        MessSettings settings = prefs.messSettings();
        MessBill bill = messRepository.billFor(month, settings);
        TextView summary = findViewById(R.id.messSummary);
        TextView caption = findViewById(R.id.messCaption);
        if (bill.balanceDuePaise() > 0) {
            summary.setText(getString(R.string.mess_summary, bill.mealCount(),
                    Money.format(bill.balanceDuePaise())));
            summary.setTextColor(getColor(R.color.warning));
        } else {
            summary.setText(R.string.mess_clear);
            summary.setTextColor(getColor(R.color.positive));
        }
        caption.setText(Money.format(settings.perMealPaise()) + " per meal");
    }

    private void bindSplit() {
        long pending = splitRepository.pendingTotalPaise();
        int groups = splitRepository.groups().size();
        TextView summary = findViewById(R.id.splitSummary);
        TextView caption = findViewById(R.id.splitCaption);
        if (pending > 0) {
            summary.setText(getString(R.string.split_summary, Money.format(pending), groups));
            summary.setTextColor(getColor(R.color.brand));
        } else {
            summary.setText(R.string.split_clear);
            summary.setTextColor(getColor(R.color.positive));
        }
        caption.setText(groups == 1 ? "1 group" : groups + " groups");
    }

    private void bindCategories() {
        LinearLayout container = findViewById(R.id.categoryContainer);
        TextView empty = findViewById(R.id.categoryEmpty);
        container.removeAllViews();

        List<Expense> expenses = expenseRepository.forMonth(month);
        Map<Category, Long> totals = ExpenseSummary.byCategory(expenses);
        if (totals.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            return;
        }
        empty.setVisibility(View.GONE);

        long biggest = 0;
        for (Long value : totals.values()) {
            biggest = Math.max(biggest, value);
        }
        for (Map.Entry<Category, Long> entry : totals.entrySet()) {
            View row = getLayoutInflater().inflate(R.layout.item_category, container, false);
            Category category = entry.getKey();
            ((MaterialCardView) row.findViewById(R.id.categoryIconBg))
                    .setCardBackgroundColor(UiUtils.categoryTintBg(category));
            ((ImageView) row.findViewById(R.id.categoryIcon))
                    .setImageResource(UiUtils.categoryImage(category));
            ((TextView) row.findViewById(R.id.categoryName)).setText(category.label());
            ((TextView) row.findViewById(R.id.categoryAmount)).setText(Money.format(entry.getValue()));
            android.widget.ProgressBar bar = row.findViewById(R.id.categoryBar);
            bar.setProgressTintList(android.content.res.ColorStateList.valueOf(
                    UiUtils.categoryColor(category)));
            bar.setProgress(biggest == 0 ? 0 : (int) (entry.getValue() * 100 / biggest));
            container.addView(row);
        }
    }

    private void bindRecent() {
        List<Expense> recent = expenseRepository.recent(4);
        recentAdapter.submit(recent);
        findViewById(R.id.recentEmpty).setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void pickPhoto(Consumer<String> onPicked) {
        photoPicker.launch(onPicked);
    }

    @Override
    public void onExpenseClick(Expense expense) {
        ExpenseDialog.show(this, expense, this::load);
    }

    @Override
    public void onExpenseDelete(Expense expense) {
        UiUtils.confirm(this, getString(R.string.delete_expense_title),
                getString(R.string.delete_expense_message, expense.title()), () -> {
                    expenseRepository.delete(expense.id());
                    UiUtils.toast(this, R.string.expense_deleted);
                    load();
                });
    }
}
