package com.example.spendwise;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private ExpenseDb db;
    private ListView lvExpenses;
    private TextView tvTotal, tvEmpty;
    private ExpenseAdapter adapter;
    private final List<Expense> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = new ExpenseDb(this);
        lvExpenses = findViewById(R.id.lvExpenses);
        tvTotal = findViewById(R.id.tvTotal);
        tvEmpty = findViewById(R.id.tvEmpty);

        adapter = new ExpenseAdapter(items);
        lvExpenses.setAdapter(adapter);

        lvExpenses.setOnItemClickListener((parent, view, position, id) -> {
            Expense e = adapter.getItem(position);
            if (e != null && e.note != null && !e.note.isEmpty()) {
                Toast.makeText(this, e.note, Toast.LENGTH_LONG).show();
            }
        });

        lvExpenses.setOnItemLongClickListener((parent, view, position, id) -> {
            Expense e = adapter.getItem(position);
            if (e != null) confirmDelete(e);
            return true;
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        items.clear();
        items.addAll(db.getAllExpenses());
        adapter.notifyDataSetChanged();

        double total = 0;
        for (Expense e : items) total += e.amount;
        tvTotal.setText(getString(R.string.history_total_format, ExpenseDb.money(total), items.size()));

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        lvExpenses.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void confirmDelete(Expense e) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    db.deleteExpense(e.id);
                    Toast.makeText(this, R.string.msg_deleted, Toast.LENGTH_SHORT).show();
                    loadData();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private class ExpenseAdapter extends ArrayAdapter<Expense> {
        ExpenseAdapter(List<Expense> list) {
            super(HistoryActivity.this, 0, list);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext())
                        .inflate(R.layout.item_expense, parent, false);
            }
            Expense e = getItem(position);
            if (e != null) {
                ((TextView) convertView.findViewById(R.id.tvItemTitle)).setText(e.title);
                ((TextView) convertView.findViewById(R.id.tvItemMeta))
                        .setText(getString(R.string.item_meta_format, e.category, e.date));
                ((TextView) convertView.findViewById(R.id.tvItemAmount))
                        .setText(getString(R.string.item_amount_format, ExpenseDb.money(e.amount)));
            }
            return convertView;
        }
    }
}
