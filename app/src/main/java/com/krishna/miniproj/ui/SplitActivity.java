package com.krishna.miniproj.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.krishna.miniproj.R;
import com.krishna.miniproj.data.DbHelper;
import com.krishna.miniproj.data.GroupRow;
import com.krishna.miniproj.data.SplitRepository;

import java.util.List;

/** List of split groups (roommates, trips, ...). */
public class SplitActivity extends AppCompatActivity implements GroupAdapter.Listener {

    private SplitRepository repository;
    private GroupAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_split);

        repository = new SplitRepository(DbHelper.instance(this));
        UiUtils.setBackNavigation(this, (MaterialToolbar) findViewById(R.id.toolbar));

        adapter = new GroupAdapter(this);
        RecyclerView list = findViewById(R.id.groupList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);

        findViewById(R.id.addGroup).setOnClickListener(view ->
                UiUtils.promptText(this, getString(R.string.new_group),
                        getString(R.string.group_name_hint), null, name -> {
                            long groupId = repository.createGroup(name);
                            UiUtils.toast(this, R.string.group_created);
                            load();
                            openGroup(groupId);
                        }));
    }

    private void openGroup(long groupId) {
        Intent intent = new Intent(this, GroupDetailActivity.class);
        intent.putExtra(GroupDetailActivity.EXTRA_GROUP_ID, groupId);
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        List<GroupRow> groups = repository.groups();
        adapter.submit(groups);
        findViewById(R.id.emptyView).setVisibility(groups.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onGroupClick(GroupRow group) {
        Intent intent = new Intent(this, GroupDetailActivity.class);
        intent.putExtra(GroupDetailActivity.EXTRA_GROUP_ID, group.id());
        startActivity(intent);
    }
}
