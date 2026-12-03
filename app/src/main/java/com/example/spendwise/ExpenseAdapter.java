package com.example.spendwise;

import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.VH> {

    /** Lets the fragment react to clicks and menu choices. */
    public interface Listener {
        void onItemClick(Expense expense);
        void onMenuAction(int menuItemId, Expense expense);
    }

    private final List<Expense> items;
    private final Listener listener;

    public ExpenseAdapter(List<Expense> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvInitial, tvTitle, tvMeta, tvAmount;
        final ImageButton btnMore;

        VH(@NonNull View itemView) {
            super(itemView);
            tvInitial = itemView.findViewById(R.id.tvInitial);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMeta = itemView.findViewById(R.id.tvMeta);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            btnMore = itemView.findViewById(R.id.btnMore);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense_card, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Expense e = items.get(position);

        holder.tvInitial.setText(e.category.isEmpty() ? "?" : e.category.substring(0, 1).toUpperCase());
        holder.tvTitle.setText(e.title);
        holder.tvMeta.setText(holder.itemView.getContext().getString(R.string.item_meta_format, e.category, e.date));
        holder.tvAmount.setText(holder.itemView.getContext().getString(R.string.item_amount_format, ExpenseDb.money(e.amount)));

        // Tap on the card
        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) listener.onItemClick(items.get(pos));
        });

        // POPUP MENU: the three-dots button
        holder.btnMore.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            Expense current = items.get(pos);

            PopupMenu popup = new PopupMenu(v.getContext(), v);
            popup.getMenuInflater().inflate(R.menu.menu_expense_popup, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                listener.onMenuAction(item.getItemId(), current);
                return true;
            });
            popup.show();
        });

        // CONTEXT MENU: long-press on the card
        holder.itemView.setOnCreateContextMenuListener((menu, v, info) -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            Expense current = items.get(pos);

            menu.setHeaderTitle(current.title);
            new MenuInflater(v.getContext()).inflate(R.menu.menu_expense_context, menu);
            for (int i = 0; i < menu.size(); i++) {
                menu.getItem(i).setOnMenuItemClickListener(item -> {
                    listener.onMenuAction(item.getItemId(), current);
                    return true;
                });
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}