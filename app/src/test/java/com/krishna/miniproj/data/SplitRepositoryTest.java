package com.krishna.miniproj.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.split.MemberBalance;
import com.krishna.miniproj.core.split.SharedExpense;
import com.krishna.miniproj.core.split.SplitEngine;
import com.krishna.miniproj.core.split.SplitMode;
import com.krishna.miniproj.core.split.Transfer;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SplitRepositoryTest {

    private Context context;
    private DbHelper helper;
    private SplitRepository repository;
    private long groupId;
    private long a;
    private long b;
    private long c;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.deleteDatabase(DbHelper.DB_NAME);
        helper = new DbHelper(context);
        repository = new SplitRepository(helper);

        groupId = repository.createGroup("Hostel 4B");
        a = repository.addMember(groupId, "Aarav");
        b = repository.addMember(groupId, "Bhavya");
        c = repository.addMember(groupId, "Chirag");
    }

    @After
    public void tearDown() {
        helper.close();
        context.deleteDatabase(DbHelper.DB_NAME);
    }

    @Test
    public void createsGroupsAndMembers() {
        List<GroupRow> groups = repository.groups();
        assertEquals(1, groups.size());
        assertEquals("Hostel 4B", groups.get(0).name());
        assertEquals(3, groups.get(0).memberCount());

        assertEquals(Arrays.asList("Aarav", "Bhavya", "Chirag"),
                Arrays.asList(repository.members(groupId).get(0).name(),
                        repository.members(groupId).get(1).name(),
                        repository.members(groupId).get(2).name()));
        assertNotNull(repository.member(a));
        assertNull(repository.member(999));
    }

    @Test
    public void rejectsBlankNamesAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> repository.createGroup("  "));
        assertThrows(IllegalArgumentException.class, () -> repository.addMember(groupId, " "));
        assertThrows(IllegalArgumentException.class, () -> repository.addMember(groupId, "aarav"));
    }

    @Test
    public void storesEqualBillAndComputesBalances() {
        long id = repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));
        assertTrue(id > 0);

        List<SharedExpense> bills = repository.expenses(groupId);
        assertEquals(1, bills.size());
        assertEquals("Chai", bills.get(0).description());
        assertEquals(Money.parse("300"), bills.get(0).amountPaise());
        assertEquals(3, bills.get(0).participantIds().size());

        Map<Long, Long> balances = repository.balances(groupId);
        assertPaise(Money.parse("200"), balances.get(a));
        assertPaise(-Money.parse("100"), balances.get(b));
        assertPaise(-Money.parse("100"), balances.get(c));
        assertEquals(Money.parse("200"), repository.pendingTotalPaise());
    }

    @Test
    public void storesCustomShares() {
        Map<Long, Long> shares = new LinkedHashMap<>();
        shares.put(a, Money.parse("400"));
        shares.put(b, Money.parse("100"));
        repository.addExpense(groupId, "Cab", Money.parse("500"), b,
                Arrays.asList(a, b), SplitMode.CUSTOM, shares, LocalDate.of(2026, 2, 11));

        SharedExpense bill = repository.expenses(groupId).get(0);
        assertEquals(SplitMode.CUSTOM, bill.mode());
        assertPaise(Money.parse("400"), bill.customShares().get(a));
        assertPaise(Money.parse("400"), repository.balances(groupId).get(b));
    }

    @Test
    public void rejectsCustomSharesThatDoNotAddUp() {
        Map<Long, Long> shares = new LinkedHashMap<>();
        shares.put(a, Money.parse("100"));
        shares.put(b, Money.parse("100"));
        assertThrows(IllegalArgumentException.class,
                () -> repository.addExpense(groupId, "Cab", Money.parse("500"), a,
                        Arrays.asList(a, b), SplitMode.CUSTOM, shares, LocalDate.of(2026, 2, 11)));
        assertTrue(repository.expenses(groupId).isEmpty());
    }

    @Test
    public void settlementClearsBalances() {
        repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));
        repository.addSettlement(groupId, b, a, Money.parse("100"), LocalDate.of(2026, 2, 12));

        Map<Long, Long> balances = repository.balances(groupId);
        assertPaise(Money.parse("100"), balances.get(a));
        assertPaise(0L, balances.get(b));
        assertPaise(-Money.parse("100"), balances.get(c));
        assertEquals(1, repository.settlementCount(groupId));

        List<Transfer> transfers = repository.settlements(groupId);
        assertEquals(1, transfers.size());
        assertEquals(new Transfer(b, a, Money.parse("100")), transfers.get(0));
    }

    @Test
    public void deletesExpenseAndRecomputesBalances() {
        long id = repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));
        repository.deleteExpense(id);
        assertTrue(repository.expenses(groupId).isEmpty());
        assertEquals(0L, repository.pendingTotalPaise());
    }

    @Test
    public void memberWithBillsCannotBeRemoved() {
        repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));
        assertFalse(repository.deleteMember(a));
        assertEquals(3, repository.members(groupId).size());

        long d = repository.addMember(groupId, "Dev");
        assertEquals(4, repository.members(groupId).size());
        assertTrue(repository.deleteMember(d));
        assertEquals(3, repository.members(groupId).size());
    }

    @Test
    public void deletingAGroupRemovesItsBillsMembersAndSettlements() {
        repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));
        repository.addSettlement(groupId, b, a, Money.parse("100"), LocalDate.of(2026, 2, 12));

        repository.deleteGroup(groupId);
        assertTrue(repository.groups().isEmpty());
        assertTrue(repository.members(groupId).isEmpty());
        assertTrue(repository.expenses(groupId).isEmpty());
        assertTrue(repository.settlements(groupId).isEmpty());
        assertEquals(0L, repository.pendingTotalPaise());
    }

    @Test
    public void pendingTotalAddsUpAcrossGroups() {
        long second = repository.createGroup("Trip");
        long d = repository.addMember(second, "Dev");
        long e = repository.addMember(second, "Esha");
        repository.addExpense(second, "Tickets", Money.parse("1000"), d,
                Arrays.asList(d, e), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 14));
        repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));

        assertEquals(Money.parse("700"), repository.pendingTotalPaise());
    }

    @Test
    public void memberBalancesAreDerivedFromBills() {
        repository.addExpense(groupId, "Chai", Money.parse("300"), a,
                Arrays.asList(a, b, c), SplitMode.EQUAL, Collections.emptyMap(),
                LocalDate.of(2026, 2, 10));
        Map<Long, Long> balances = repository.balances(groupId);
        Map<Long, String> names = repository.memberNames(groupId);

        for (Map.Entry<Long, Long> entry : balances.entrySet()) {
            MemberBalance balance = new MemberBalance(entry.getKey(), names.get(entry.getKey()),
                    SplitEngine.totalPaidBy(repository.expenses(groupId), entry.getKey()),
                    SplitEngine.totalShareOf(repository.expenses(groupId), entry.getKey()),
                    entry.getValue());
            assertEquals(balance.paidPaise() - balance.sharePaise(), balance.netPaise());
        }
    }

    private static void assertPaise(long expected, Long actual) {
        assertNotNull("Missing balance", actual);
        assertEquals(expected, actual.longValue());
    }
}
