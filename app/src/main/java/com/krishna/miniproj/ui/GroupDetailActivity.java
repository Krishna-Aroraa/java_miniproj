package com.krishna.miniproj.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.core.mess.MessSettings;
import com.krishna.miniproj.core.split.SettlementCalculator;
import com.krishna.miniproj.core.split.SharedExpense;
import com.krishna.miniproj.core.split.Transfer;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.GroupRow;
import com.krishna.miniproj.data.Member;
import com.krishna.miniproj.data.SplitRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** One group: member balances, shared bills and the settle-up suggestions. */
public class GroupDetailActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_ID = "group_id";

    private long groupId;
    private SplitRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        groupId = getIntent().getLongExtra(EXTRA_GROUP_ID, -1L);
        if (groupId <= 0) {
            finish();
            return;
        }
        setContentView(R.layout.activity_group_detail);

        repository = new SplitRepository(DbHelper.instance(this));
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        UiUtils.setBackNavigation(this, toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_add_member) {
                addMember();
                return true;
            }
            if (id == R.id.action_remove_member) {
                showRemoveMember();
                return true;
            }
            if (id == R.id.action_settle_up) {
                showSettleUp();
                return true;
            }
            if (id == R.id.action_delete_group) {
                confirmDeleteGroup();
                return true;
            }
            return false;
        });

        findViewById(R.id.addBill).setOnClickListener(view ->
                BillDialog.show(this, groupId, this::load));
        findViewById(R.id.settleButton).setOnClickListener(view -> showSettleUp());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        GroupRow group = repository.group(groupId);
        if (group == null) {
            finish();
            return;
        }
        ((MaterialToolbar) findViewById(R.id.toolbar)).setTitle(group.name());
        ((ImageView) findViewById(R.id.groupHeroIcon)).setImageResource(UiUtils.groupImage(group.name()));
        ((TextView) findViewById(R.id.groupSubtitle)).setText(getString(
                R.string.members_count, group.memberCount(), Money.format(group.totalPaise())));

        bindMembers();
        bindBills();
    }

    private void bindMembers() {
        LinearLayout container = findViewById(R.id.memberContainer);
        container.removeAllViews();

        Map<Long, Long> balances = repository.balances(groupId);
        List<Member> members = repository.members(groupId);
        List<SharedExpense> bills = repository.expenses(groupId);

        for (Member member : members) {
            long net = balances.getOrDefault(member.id(), 0L);
            long paid = com.krishna.miniproj.core.split.SplitEngine.totalPaidBy(bills, member.id());
            long share = com.krishna.miniproj.core.split.SplitEngine.totalShareOf(bills, member.id());

            View row = getLayoutInflater().inflate(R.layout.item_member, container, false);
            ImageView avatar = row.findViewById(R.id.memberAvatar);
            avatar.setBackgroundTintList(ColorStateList.valueOf(UiUtils.avatarColor(member.name())));
            ((TextView) row.findViewById(R.id.memberName)).setText(member.name());

            TextView netView = row.findViewById(R.id.netAmount);
            if (net > 0) {
                netView.setText(Money.format(net) + " " + getString(R.string.owes_you));
                netView.setTextColor(getColor(R.color.positive));
            } else if (net < 0) {
                netView.setText(Money.format(-net) + " " + getString(R.string.you_owe));
                netView.setTextColor(getColor(R.color.negative));
            } else {
                netView.setText(R.string.settled_label);
                netView.setTextColor(getColor(R.color.text_secondary));
            }

            ((TextView) row.findViewById(R.id.paidShare)).setText(
                    "paid " + Money.format(paid) + " · share " + Money.format(share));
            container.addView(row);
        }
    }

    private void bindBills() {
        LinearLayout container = findViewById(R.id.billContainer);
        View empty = findViewById(R.id.billEmpty);
        container.removeAllViews();

        List<SharedExpense> bills = repository.expenses(groupId);
        empty.setVisibility(bills.isEmpty() ? View.VISIBLE : View.GONE);
        Map<Long, String> names = repository.memberNames(groupId);

        for (SharedExpense bill : bills) {
            View row = getLayoutInflater().inflate(R.layout.item_bill, container, false);
            ((ImageView) row.findViewById(R.id.billIcon)).setImageResource(UiUtils.billImage(bill.description()));
            ((TextView) row.findViewById(R.id.description)).setText(bill.description());
            String payer = names.getOrDefault(bill.paidByMemberId(), "?");
            ((TextView) row.findViewById(R.id.subtitle)).setText(
                    getString(R.string.paid_by_member, payer)
                            + " · " + getString(R.string.shared_by, bill.participantIds().size())
                            + " · " + UiUtils.shortDate(bill.date()));
            ((TextView) row.findViewById(R.id.amount)).setText(Money.format(bill.amountPaise()));
            row.findViewById(R.id.billDelete).setOnClickListener(view ->
                    UiUtils.confirm(this, getString(R.string.delete_bill_title),
                            getString(R.string.delete_bill_message, bill.description()), () -> {
                                repository.deleteExpense(bill.id());
                                UiUtils.toast(this, R.string.bill_deleted);
                                load();
                            }));
            container.addView(row);
        }
    }

    private void addMember() {
        UiUtils.promptText(this, getString(R.string.add_member),
                getString(R.string.member_name_hint), null, name -> {
                    try {
                        repository.addMember(groupId, name);
                        UiUtils.toast(this, R.string.member_added);
                        load();
                    } catch (IllegalArgumentException error) {
                        UiUtils.toast(this, error.getMessage());
                    }
                });
    }

    private void showRemoveMember() {
        List<Member> members = repository.members(groupId);
        if (members.isEmpty()) {
            return;
        }
        String[] names = new String[members.size()];
        for (int i = 0; i < members.size(); i++) {
            names[i] = members.get(i).name();
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.remove_member_menu)
                .setItems(names, (dialog, which) -> {
                    Member member = members.get(which);
                    UiUtils.confirm(this, getString(R.string.remove_member, member.name()),
                            getString(R.string.remove_member_message), () -> {
                                if (repository.deleteMember(member.id())) {
                                    UiUtils.toast(this, R.string.member_removed);
                                    load();
                                } else {
                                    UiUtils.toast(this, R.string.cannot_remove_member_with_bills);
                                }
                            });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showSettleUp() {
        List<Transfer> transfers;
        try {
            transfers = SettlementCalculator.settle(repository.balances(groupId));
        } catch (IllegalArgumentException error) {
            UiUtils.toast(this, error.getMessage());
            return;
        }
        if (transfers.isEmpty()) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.settle_up)
                    .setMessage(R.string.settled_up)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return;
        }

        Map<Long, String> names = repository.memberNames(groupId);
        View settleView = getLayoutInflater().inflate(R.layout.dialog_settle_up, null);
        LinearLayout transferContainer = settleView.findViewById(R.id.transferContainer);
        for (Transfer transfer : transfers) {
            View row = getLayoutInflater().inflate(R.layout.item_transfer, transferContainer, false);
            String from = names.getOrDefault(transfer.fromMemberId(), "?");
            String to = names.getOrDefault(transfer.toMemberId(), "?");
            row.findViewById(R.id.fromAvatar).setBackgroundTintList(
                    ColorStateList.valueOf(UiUtils.avatarColor(from)));
            row.findViewById(R.id.toAvatar).setBackgroundTintList(
                    ColorStateList.valueOf(UiUtils.avatarColor(to)));
            ((TextView) row.findViewById(R.id.fromName)).setText(from);
            ((TextView) row.findViewById(R.id.toName)).setText(to);
            ((TextView) row.findViewById(R.id.transferAmount)).setText(Money.format(transfer.amountPaise()));
            transferContainer.addView(row);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settle_up)
                .setView(settleView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.record_settlement, (dialog, which) -> {
                    for (Transfer transfer : transfers) {
                        repository.addSettlement(groupId, transfer.fromMemberId(),
                                transfer.toMemberId(), transfer.amountPaise(), LocalDate.now());
                    }
                    UiUtils.toast(this, R.string.settlement_done);
                    load();
                })
                .show();
    }

    private void confirmDeleteGroup() {
        GroupRow group = repository.group(groupId);
        if (group == null) {
            return;
        }
        UiUtils.confirm(this, getString(R.string.delete_group),
                getString(R.string.delete_group_message, group.name()), () -> {
                    repository.deleteGroup(groupId);
                    UiUtils.toast(this, R.string.group_deleted);
                    finish();
                });
    }
}
