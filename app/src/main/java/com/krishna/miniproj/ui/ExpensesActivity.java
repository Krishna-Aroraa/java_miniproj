package com.krishna.miniproj.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Expense;
import com.krishna.miniproj.core.ExpenseSummary;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.ExpenseRepository;

import java.time.YearMonth;
import java.util.List;
import java.util.function.Consumer;

/** Month-by-month list of personal expenses with add/edit/delete. */
public class ExpensesActivity extends AppCompatActivity implements ExpenseAdapter.Listener, PhotoPicker.Host {

    private YearMonth month = YearMonth.now();
    private ExpenseRepository repository;
    private ExpenseAdapter adapter;
    private PhotoPicker photoPicker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expenses);
        photoPicker = new PhotoPicker(this);

        repository = new ExpenseRepository(DbHelper.instance(this));

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        UiUtils.setBackNavigation(this, toolbar);

        adapter = new ExpenseAdapter(this);
        RecyclerView list = findViewById(R.id.expenseList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.prevMonth).setOnClickListener(view -> {
            month = month.minusMonths(1);
            load();
        });
        findViewById(R.id.nextMonth).setOnClickListener(view -> {
            month = month.plusMonths(1);
            load();
        });
        findViewById(R.id.addExpense).setOnClickListener(view ->
                ExpenseDialog.show(this, null, this::load));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        List<Expense> expenses = repository.forMonth(month);
        adapter.submit(expenses);
        ((TextView) findViewById(R.id.monthLabel)).setText(UiUtils.month(month));
        ((TextView) findViewById(R.id.totalLabel)).setText(
                getString(R.string.month_total, Money.format(ExpenseSummary.total(expenses))));
        findViewById(R.id.emptyView).setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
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
                    repository.delete(expense.id());
                    UiUtils.toast(this, R.string.expense_deleted);
                    load();
                });
    }
}
