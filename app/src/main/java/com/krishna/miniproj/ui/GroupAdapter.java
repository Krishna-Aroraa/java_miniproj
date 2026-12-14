package com.krishna.miniproj.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Money;
import com.krishna.miniproj.data.GroupRow;

import java.util.ArrayList;
import java.util.List;

/** Group list on the split screen. */
public class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.GroupHolder> {

    public interface Listener {
        void onGroupClick(GroupRow group);
    }

    private final List<GroupRow> items = new ArrayList<>();
    private final Listener listener;

    public GroupAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<GroupRow> groups) {
        items.clear();
        items.addAll(groups);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GroupHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_group, parent, false);
        return new GroupHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupHolder holder, int position) {
        GroupRow group = items.get(position);
        holder.icon.setImageResource(UiUtils.groupImage(group.name()));
        holder.name.setText(group.name());
        holder.subtitle.setText(holder.itemView.getContext().getString(
                R.string.members_count, group.memberCount(), Money.format(group.totalPaise())));
        holder.itemView.setOnClickListener(view -> listener.onGroupClick(group));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class GroupHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView subtitle;

        GroupHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.groupIcon);
            name = itemView.findViewById(R.id.groupName);
            subtitle = itemView.findViewById(R.id.groupSubtitle);
        }
    }
}
