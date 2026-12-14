package com.krishna.miniproj.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;

import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Expense;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MealType;
import com.krishna.miniproj.data.AppPrefs;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.ExpenseRepository;
import com.krishna.miniproj.data.MessRepository;
import com.krishna.miniproj.data.SplitRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Arrays;

/** Smoke tests that every screen inflates and shows the data it was given. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ScreensTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        DbHelper.resetInstance();
        context.deleteDatabase(DbHelper.DB_NAME);
        new AppPrefs(context).clearAll();
    }

    @After
    public void tearDown() {
        DbHelper.resetInstance();
        context.deleteDatabase(DbHelper.DB_NAME);
    }

    private void addExpense(long rupees) {
        new ExpenseRepository(DbHelper.instance(context)).add(
                new Expense("Canteen", Category.FOOD, rupees * 100, LocalDate.now(), ""));
    }

    private static String text(android.app.Activity root, int id) {
        return ((TextView) root.findViewById(id)).getText().toString();
    }

    @Test
    public void dashboardShowsMonthSpendingAndBudget() {
        addExpense(450);
        new AppPrefs(context).setBudgetPaise(Money.parse("5000"));

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(Money.format(Money.parse("450")), text(activity, R.id.spentAmount));
                assertTrue(text(activity, R.id.budgetCaption).contains("5,000"));
                assertEquals(View.VISIBLE, activity.findViewById(R.id.budgetProgress).getVisibility());
                assertEquals(1, ((androidx.recyclerview.widget.RecyclerView)
                        activity.findViewById(R.id.recentList)).getAdapter().getItemCount());
            });
        }
    }

    @Test
    public void dashboardWithoutBudgetHidesProgress() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(View.GONE, activity.findViewById(R.id.budgetProgress).getVisibility());
                assertEquals(activity.getString(R.string.no_budget_set),
                        text(activity, R.id.budgetCaption));
                assertEquals(View.VISIBLE, activity.findViewById(R.id.recentEmpty).getVisibility());
            });
        }
    }

    @Test
    public void expenseScreenListsTheMonth() {
        addExpense(120);
        addExpense(80);

        try (ActivityScenario<ExpensesActivity> scenario = ActivityScenario.launch(ExpensesActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(UiUtils.month(YearMonth.now()), text(activity, R.id.monthLabel));
                assertTrue(text(activity, R.id.totalLabel).contains("200"));
                assertEquals(2, ((androidx.recyclerview.widget.RecyclerView)
                        activity.findViewById(R.id.expenseList)).getAdapter().getItemCount());
                assertEquals(View.GONE, activity.findViewById(R.id.emptyView).getVisibility());
            });
        }
    }

    @Test
    public void messScreenShowsBillFromMealsAndCharges() {
        MessRepository mess = new MessRepository(DbHelper.instance(context));
        mess.toggleMeal(LocalDate.now(), MealType.BREAKFAST);
        mess.toggleMeal(LocalDate.now(), MealType.LUNCH);
        mess.addExtrasPaise(YearMonth.now(), Money.parse("100"));

        try (ActivityScenario<MessActivity> scenario = ActivityScenario.launch(MessActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(Money.format(Money.parse("100")), text(activity, R.id.mealsValue));
                assertEquals(Money.format(Money.parse("200")), text(activity, R.id.totalValue));
                assertEquals(Money.format(Money.parse("200")), text(activity, R.id.dueValue));
                assertTrue(((com.google.android.material.checkbox.MaterialCheckBox)
                        activity.findViewById(R.id.mealBreakfast)).isChecked());
                assertTrue(!((com.google.android.material.checkbox.MaterialCheckBox)
                        activity.findViewById(R.id.mealDinner)).isChecked());
            });
        }
    }

    @Test
    public void splitScreenListsGroups() {
        SplitRepository split = new SplitRepository(DbHelper.instance(context));
        long groupId = split.createGroup("Hostel 4B");
        long a = split.addMember(groupId, "Aarav");
        long b = split.addMember(groupId, "Bhavya");
        split.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b), com.krishna.miniproj.core.split.SplitMode.EQUAL,
                java.util.Collections.emptyMap(), LocalDate.now());

        try (ActivityScenario<SplitActivity> scenario = ActivityScenario.launch(SplitActivity.class)) {
            scenario.onActivity(activity -> {
                assertEquals(1, ((androidx.recyclerview.widget.RecyclerView)
                        activity.findViewById(R.id.groupList)).getAdapter().getItemCount());
                assertEquals(View.GONE, activity.findViewById(R.id.emptyView).getVisibility());
            });
        }

        Intent intent = new Intent(context, GroupDetailActivity.class);
        intent.putExtra(GroupDetailActivity.EXTRA_GROUP_ID, groupId);
        try (ActivityScenario<GroupDetailActivity> scenario =
                     ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                LinearLayout members = activity.findViewById(R.id.memberContainer);
                LinearLayout bills = activity.findViewById(R.id.billContainer);
                assertEquals(2, members.getChildCount());
                assertEquals(1, bills.getChildCount());
                assertTrue(text(activity, R.id.groupSubtitle).contains("2 member"));
                assertEquals(View.GONE, activity.findViewById(R.id.billEmpty).getVisibility());
            });
        }
    }

    @Test
    public void settingsSavesBudgetAndMessRates() {
        try (ActivityScenario<SettingsActivity> scenario = ActivityScenario.launch(SettingsActivity.class)) {
            scenario.onActivity(activity -> {
                ((com.google.android.material.textfield.TextInputEditText)
                        activity.findViewById(R.id.budgetInput)).setText("4000");
                ((com.google.android.material.textfield.TextInputEditText)
                        activity.findViewById(R.id.nameInput)).setText("Krishna");
                ((com.google.android.material.textfield.TextInputEditText)
                        activity.findViewById(R.id.messMealInput)).setText("60");
                activity.findViewById(R.id.saveButton).performClick();
            });
        }
        AppPrefs prefs = new AppPrefs(context);
        assertEquals(Money.parse("4000"), prefs.budgetPaise());
        assertEquals("Krishna", prefs.studentName());
        assertEquals(Money.parse("60"), prefs.messSettings().perMealPaise());
    }

    @Test
    public void addBillButtonOpensDialog() {
        SplitRepository split = new SplitRepository(DbHelper.instance(context));
        long groupId = split.createGroup("Trip");
        split.addMember(groupId, "Aarav");
        split.addMember(groupId, "Bhavya");

        Intent intent = new Intent(context, GroupDetailActivity.class);
        intent.putExtra(GroupDetailActivity.EXTRA_GROUP_ID, groupId);
        try (ActivityScenario<GroupDetailActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.addBill).performClick();
                assertNotNull(org.robolectric.shadows.ShadowDialog.getLatestDialog());
                assertTrue(org.robolectric.shadows.ShadowDialog.getLatestDialog().isShowing());
            });
        }
    }

    @Test
    public void dashboardAndExpenseItemsShowCategoryAndItemImages() {
        ExpenseRepository repo = new ExpenseRepository(DbHelper.instance(context));
        repo.add(new Expense("Evening chai", Category.FOOD, 3000, LocalDate.now(), ""));
        repo.add(new Expense("Notebook", Category.STATIONERY, 12000, LocalDate.now(), ""));

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                LinearLayout categories = activity.findViewById(R.id.categoryContainer);
                assertEquals(2, categories.getChildCount());
                ImageView catIcon = categories.getChildAt(0).findViewById(R.id.categoryIcon);
                assertNotNull(catIcon.getDrawable());
            });
        }

        try (ActivityScenario<ExpensesActivity> scenario = ActivityScenario.launch(ExpensesActivity.class)) {
            scenario.onActivity(activity -> {
                androidx.recyclerview.widget.RecyclerView list = activity.findViewById(R.id.expenseList);
                androidx.recyclerview.widget.RecyclerView.ViewHolder holder = list.getAdapter()
                        .createViewHolder(list, list.getAdapter().getItemViewType(0));
                list.getAdapter().bindViewHolder(holder, 0);
                ImageView badgeImage = holder.itemView.findViewById(R.id.badgeImage);
                assertNotNull(badgeImage.getDrawable());
            });
        }

        assertEquals(R.drawable.img_item_coffee, UiUtils.expenseImage("Evening chai", Category.FOOD));
        assertEquals(R.drawable.img_item_groceries, UiUtils.billImage("Groceries"));
        assertEquals(R.drawable.img_group_trip, UiUtils.groupImage("Goa Trip"));
        assertEquals(R.drawable.img_group_hostel, UiUtils.groupImage("Hostel 4B"));
    }
}
