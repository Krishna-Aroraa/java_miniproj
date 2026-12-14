package com.krishna.miniproj.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.krishna.miniproj.R;
import com.krishna.miniproj.core.Expense;
import com.krishna.miniproj.core.Money;

import java.util.ArrayList;
import java.util.List;

/** Shows expenses in the dashboard and on the expenses screen. */
public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ExpenseHolder> {

    public interface Listener {
        void onExpenseClick(Expense expense);

        void onExpenseDelete(Expense expense);
    }

    private final List<Expense> items = new ArrayList<>();
    private final Listener listener;
    private boolean showDelete = true;

    public ExpenseAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setShowDelete(boolean showDelete) {
        this.showDelete = showDelete;
    }

    public void submit(List<Expense> expenses) {
        items.clear();
        items.addAll(expenses);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExpenseHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseHolder holder, int position) {
        Expense expense = items.get(position);
        holder.badgeCard.setCardBackgroundColor(UiUtils.categoryTintBg(expense.category()));
        int fallback = UiUtils.expenseImage(expense.title(), expense.category());
        boolean hasPhoto = UiUtils.loadPhoto(holder.badgeImage, expense.photoUri(), fallback);
        if (hasPhoto) {
            holder.badgeImage.setPadding(0, 0, 0, 0);
            holder.badgeImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
            holder.badgeCard.setOnClickListener(view ->
                    UiUtils.showPhotoPreview(view.getContext(), expense.title(), expense.photoUri()));
        } else {
            int pad = (int) (6 * holder.itemView.getResources().getDisplayMetrics().density);
            holder.badgeImage.setPadding(pad, pad, pad, pad);
            holder.badgeImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
            holder.badgeCard.setOnClickListener(view -> {
                if (listener != null) {
                    listener.onExpenseClick(expense);
                }
            });
        }

        holder.title.setText(expense.title());
        String subtitle = expense.category().label() + " · " + UiUtils.shortDate(expense.date());
        if (!expense.note().isEmpty()) {
            subtitle = subtitle + " · " + expense.note();
        }
        holder.subtitle.setText(subtitle);
        holder.amount.setText(Money.format(expense.amountPaise()));

        holder.itemView.setOnClickListener(view -> {
            if (listener != null) {
                listener.onExpenseClick(expense);
            }
        });
        holder.delete.setVisibility(showDelete ? View.VISIBLE : View.GONE);
        holder.delete.setOnClickListener(view -> {
            if (listener != null) {
                listener.onExpenseDelete(expense);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ExpenseHolder extends RecyclerView.ViewHolder {
        final MaterialCardView badgeCard;
        final ImageView badgeImage;
        final TextView title;
        final TextView subtitle;
        final TextView amount;
        final ImageButton delete;

        ExpenseHolder(@NonNull View itemView) {
            super(itemView);
            badgeCard = itemView.findViewById(R.id.badgeCard);
            badgeImage = itemView.findViewById(R.id.badgeImage);
            title = itemView.findViewById(R.id.title);
            subtitle = itemView.findViewById(R.id.subtitle);
            amount = itemView.findViewById(R.id.amount);
            delete = itemView.findViewById(R.id.delete);
        }
    }
}
