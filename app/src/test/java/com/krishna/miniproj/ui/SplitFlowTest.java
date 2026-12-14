package com.krishna.miniproj.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;

import com.google.android.material.appbar.MaterialToolbar;
import com.krishna.miniproj.R;
import com.krishna.miniproj.data.AppPrefs;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.GroupRow;
import com.krishna.miniproj.data.SplitRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.List;

/** Walks the whole split-manager flow the way a user would tap through it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SplitFlowTest {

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

    /** Runs whatever the dialogs posted to the main thread (Robolectric pauses the looper). */
    private static void idle() {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private static AlertDialog latestDialog() {
        return (AlertDialog) ShadowDialog.getLatestDialog();
    }

    private static void type(AlertDialog dialog, int id, String text) {
        EditText input = dialog.findViewById(id);
        assertNotNull("missing input " + id, input);
        input.setText(text);
    }

    private static void save(AlertDialog dialog) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        idle();
    }

    @Test
    public void createGroupThroughTheFab() {
        try (ActivityScenario<SplitActivity> scenario = ActivityScenario.launch(SplitActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.addGroup).performClick();
                idle();

                AlertDialog dialog = latestDialog();
                assertNotNull("no dialog opened", dialog);
                assertTrue(dialog.isShowing());
                type(dialog, R.id.textInput, "Hostel 4B");
                save(dialog);
                assertFalse("dialog should close after saving", dialog.isShowing());

                List<GroupRow> groups = new SplitRepository(DbHelper.instance(context)).groups();
                assertEquals(1, groups.size());
                assertEquals("Hostel 4B", groups.get(0).name());
                assertEquals(View.GONE, activity.findViewById(R.id.emptyView).getVisibility());
            });
        }
    }

    @Test
    public void emptyNameIsRejected() {
        try (ActivityScenario<SplitActivity> scenario = ActivityScenario.launch(SplitActivity.class)) {
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.addGroup).performClick();
                idle();

                AlertDialog dialog = latestDialog();
                save(dialog);
                assertTrue("dialog stays open when the name is blank", dialog.isShowing());
                assertEquals(0, new SplitRepository(DbHelper.instance(context)).groups().size());
            });
        }
    }

    @Test
    public void groupRowShowsCountAndTotal() {
        SplitRepository repository = new SplitRepository(DbHelper.instance(context));
        long groupId = repository.createGroup("Flat 302");
        repository.addMember(groupId, "Aarav");
        repository.addMember(groupId, "Bhavya");

        try (ActivityScenario<SplitActivity> scenario = ActivityScenario.launch(SplitActivity.class)) {
            scenario.onActivity(activity -> {
                RecyclerView list = activity.findViewById(R.id.groupList);
                RecyclerView.ViewHolder holder = list.getAdapter()
                        .createViewHolder(list, list.getAdapter().getItemViewType(0));
                list.getAdapter().bindViewHolder(holder, 0);
                TextView name = holder.itemView.findViewById(R.id.groupName);
                TextView subtitle = holder.itemView.findViewById(R.id.groupSubtitle);
                assertEquals("Flat 302", name.getText().toString());
                assertTrue(subtitle.getText().toString().contains("2 member"));
            });
        }
    }

    @Test
    public void addMembersBillAndSettle() {
        final SplitRepository repository = new SplitRepository(DbHelper.instance(context));
        long groupId = repository.createGroup("Goa trip");

        Intent intent = new Intent(context, GroupDetailActivity.class);
        intent.putExtra(GroupDetailActivity.EXTRA_GROUP_ID, groupId);

        try (ActivityScenario<GroupDetailActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);

                addMemberThroughMenu(toolbar, "Aarav");
                addMemberThroughMenu(toolbar, "Bhavya");

                LinearLayout members = activity.findViewById(R.id.memberContainer);
                assertEquals(2, members.getChildCount());
                assertEquals(View.VISIBLE, activity.findViewById(R.id.billEmpty).getVisibility());

                // Add a shared bill.
                activity.findViewById(R.id.addBill).performClick();
                idle();
                AlertDialog bill = latestDialog();
                assertNotNull(bill);
                type(bill, R.id.descriptionInput, "Petrol");
                type(bill, R.id.amountInput, "900");
                save(bill);

                assertEquals(1, repository.expenses(groupId).size());
                LinearLayout bills = activity.findViewById(R.id.billContainer);
                assertEquals(1, bills.getChildCount());

                // Settle up should offer a payment.
                activity.findViewById(R.id.settleButton).performClick();
                idle();
                AlertDialog settle = latestDialog();
                assertNotNull(settle);
                assertTrue(settle.isShowing());
            });
        }
    }

    private void addMemberThroughMenu(MaterialToolbar toolbar, String name) {
        toolbar.getMenu().performIdentifierAction(R.id.action_add_member, 0);
        idle();
        AlertDialog dialog = latestDialog();
        assertNotNull("no add-member dialog", dialog);
        type(dialog, R.id.textInput, name);
        save(dialog);
    }
}
