package com.krishna.miniproj.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MealType;
import com.krishna.miniproj.core.mess.MessBill;
import com.krishna.miniproj.core.mess.MessSettings;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.time.YearMonth;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MessRepositoryTest {

    private static final YearMonth FEB = YearMonth.of(2026, 2);
    private static final MessSettings SETTINGS =
            new MessSettings(0L, Money.parse("50"));

    private Context context;
    private DbHelper helper;
    private MessRepository repository;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DbHelper.DB_NAME);
        helper = new DbHelper(context);
        repository = new MessRepository(helper);
    }

    @After
    public void tearDown() {
        helper.close();
        context.deleteDatabase(DbHelper.DB_NAME);
    }

    @Test
    public void togglingAMealAddsThenRemovesIt() {
        LocalDate day = LocalDate.of(2026, 2, 5);
        assertFalse(repository.hasMeal(day, MealType.LUNCH));

        assertTrue(repository.toggleMeal(day, MealType.LUNCH));
        assertTrue(repository.hasMeal(day, MealType.LUNCH));

        assertFalse(repository.toggleMeal(day, MealType.LUNCH));
        assertFalse(repository.hasMeal(day, MealType.LUNCH));
        assertTrue(repository.mealsFor(FEB).isEmpty());
    }

    @Test
    public void keepsMealsOfDifferentTypesAndMonthsApart() {
        repository.toggleMeal(LocalDate.of(2026, 2, 5), MealType.BREAKFAST);
        repository.toggleMeal(LocalDate.of(2026, 2, 5), MealType.DINNER);
        repository.toggleMeal(LocalDate.of(2026, 3, 1), MealType.LUNCH);

        assertEquals(2, repository.mealsFor(FEB).size());
        assertEquals(1, repository.mealsFor(YearMonth.of(2026, 3)).size());
    }

    @Test
    public void billUsesMealsExtrasAndPayments() {
        repository.toggleMeal(LocalDate.of(2026, 2, 1), MealType.BREAKFAST);
        repository.toggleMeal(LocalDate.of(2026, 2, 1), MealType.LUNCH);
        repository.toggleMeal(LocalDate.of(2026, 2, 2), MealType.DINNER);
        repository.addExtrasPaise(FEB, Money.parse("100"));
        repository.addPaymentPaise(FEB, Money.parse("50"));

        MessBill bill = repository.billFor(FEB, SETTINGS);
        assertEquals(3, bill.mealCount());
        assertEquals(Money.parse("150"), bill.mealCostPaise());
        assertEquals(Money.parse("250"), bill.totalPaise());
        assertEquals(Money.parse("200"), bill.balanceDuePaise());
    }

    @Test
    public void extraChargesAndPaymentsAccumulate() {
        repository.addExtrasPaise(FEB, 1000);
        repository.addExtrasPaise(FEB, 250);
        repository.addPaymentPaise(FEB, 1000);
        assertEquals(1250L, repository.extrasPaise(FEB));
        assertEquals(1000L, repository.paidPaise(FEB));
        assertEquals(0L, repository.extrasPaise(YearMonth.of(2026, 4)));
    }

    @Test
    public void pendingTotalAddsEveryMonthWithActivity() {
        repository.addExtrasPaise(YearMonth.of(2026, 1), Money.parse("300"));
        repository.addExtrasPaise(YearMonth.of(2026, 2), Money.parse("500"));
        repository.addPaymentPaise(YearMonth.of(2026, 2), Money.parse("200"));
        assertEquals(Money.parse("600"), repository.pendingTotalPaise(SETTINGS));
    }
}
