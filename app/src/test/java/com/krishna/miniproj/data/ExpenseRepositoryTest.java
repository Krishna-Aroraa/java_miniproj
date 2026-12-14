package com.krishna.miniproj.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.krishna.miniproj.core.Category;
import com.krishna.miniproj.core.Expense;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ExpenseRepositoryTest {

    private Context context;
    private DbHelper helper;
    private ExpenseRepository repository;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DbHelper.DB_NAME);
        helper = new DbHelper(context);
        repository = new ExpenseRepository(helper);
    }

    @After
    public void tearDown() {
        helper.close();
        context.deleteDatabase(DbHelper.DB_NAME);
    }

    private Expense expense(String title, Category category, long rupees, LocalDate date) {
        return new Expense(title, category, rupees * 100, date, "note");
    }

    @Test
    public void savesAndReadsBackAnExpense() {
        long id = repository.add(expense("Chai", Category.FOOD, 30, LocalDate.of(2026, 2, 3)));
        assertTrue(id > 0);

        List<Expense> saved = repository.all();
        assertEquals(1, saved.size());
        Expense expense = saved.get(0);
        assertEquals(id, expense.id());
        assertEquals("Chai", expense.title());
        assertEquals(Category.FOOD, expense.category());
        assertEquals(3000L, expense.amountPaise());
        assertEquals(LocalDate.of(2026, 2, 3), expense.date());
    }

    @Test
    public void updatesAnExistingExpense() {
        long id = repository.add(expense("Chai", Category.FOOD, 30, LocalDate.of(2026, 2, 3)));
        Expense original = repository.all().get(0);

        Expense edited = new Expense(id, "Filter coffee", Category.FOOD, 4500,
                LocalDate.of(2026, 2, 4), "with friends");
        repository.update(edited);

        List<Expense> saved = repository.all();
        assertEquals(1, saved.size());
        assertEquals("Filter coffee", saved.get(0).title());
        assertEquals(4500L, saved.get(0).amountPaise());
        assertEquals("with friends", saved.get(0).note());
        assertThrows(IllegalArgumentException.class,
                () -> repository.update(new Expense("No id", Category.OTHER, 100, LocalDate.now(), "")));
    }

    @Test
    public void deletesExpense() {
        long id = repository.add(expense("Chai", Category.FOOD, 30, LocalDate.of(2026, 2, 3)));
        repository.delete(id);
        assertTrue(repository.all().isEmpty());
    }

    @Test
    public void filtersByMonthAndKeepsTotal() {
        repository.add(expense("Jan chai", Category.FOOD, 30, LocalDate.of(2026, 1, 31)));
        repository.add(expense("Feb lunch", Category.FOOD, 120, LocalDate.of(2026, 2, 1)));
        repository.add(expense("Feb bus", Category.TRAVEL, 80, LocalDate.of(2026, 2, 14)));

        assertEquals(2, repository.forMonth(YearMonth.of(2026, 2)).size());
        assertEquals(20000L, repository.totalForMonth(YearMonth.of(2026, 2)));
        assertEquals(3000L, repository.totalForMonth(YearMonth.of(2026, 1)));
        assertEquals(0L, repository.totalForMonth(YearMonth.of(2025, 12)));
    }

    @Test
    public void recentIsNewestFirstAndLimited() {
        repository.add(expense("Older", Category.FOOD, 10, LocalDate.of(2026, 2, 1)));
        repository.add(expense("Newest", Category.FOOD, 30, LocalDate.of(2026, 2, 20)));
        repository.add(expense("Middle", Category.FOOD, 20, LocalDate.of(2026, 2, 10)));

        List<Expense> recent = repository.recent(2);
        assertEquals(2, recent.size());
        assertEquals("Newest", recent.get(0).title());
        assertEquals("Middle", recent.get(1).title());
    }

    @Test
    public void keepsUnknownCategoryAsOther() {
        // Simulates data written by an older version of the app.
        helper.getWritableDatabase().execSQL(
                "INSERT INTO expenses(title, category, amount_paise, expense_date, note)"
                        + " VALUES ('Legacy', 'CANTEEN', 1000, '2026-02-02', '')");
        assertEquals(Category.OTHER, repository.all().get(0).category());
    }

    @Test
    public void savesAndUpdatesPhotoUri() {
        Expense withPhoto = new Expense(0L, "Canteen thali", Category.FOOD, 12000,
                LocalDate.of(2026, 2, 10), "receipt", "content://media/external/images/42");
        long id = repository.add(withPhoto);

        Expense saved = repository.all().get(0);
        assertEquals(id, saved.id());
        assertEquals("content://media/external/images/42", saved.photoUri());

        Expense updated = new Expense(id, "Canteen thali", Category.FOOD, 12000,
                LocalDate.of(2026, 2, 10), "receipt", "");
        repository.update(updated);
        assertEquals("", repository.all().get(0).photoUri());
    }
}
