package com.example.spendwise;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class ExpensesFragment extends Fragment implements ExpenseAdapter.Listener {

    private ExpenseDb db;
    private final List<Expense> items = new ArrayList<>();
    private ExpenseAdapter adapter;
    private RecyclerView rvExpenses;
    private TextView tvSummary, tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_expenses, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new ExpenseDb(requireContext());

        rvExpenses = view.findViewById(R.id.rvExpenses);
        tvSummary = view.findViewById(R.id.tvListSummary);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        adapter = new ExpenseAdapter(items, this);
        rvExpenses.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvExpenses.setAdapter(adapter);

        view.findViewById(R.id.fabAdd).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AddExpenseActivity.class)));

        // Reload when the Options menu changes the sort order
        getParentFragmentManager().setFragmentResultListener(HomeActivity.RESULT_SORT,
                getViewLifecycleOwner(), (key, result) -> load());
    }

    @Override
    public void onResume() {
        super.onResume();
        load();     // refresh after coming back from Add/Edit screens
    }

    private void load() {
        items.clear();
        items.addAll(db.getAllExpenses(db.getSortMode()));
        adapter.notifyDataSetChanged();

        double total = 0;
        for (Expense e : items) total += e.amount;
        tvSummary.setText(getString(R.string.expenses_summary_format, items.size(), ExpenseDb.money(total)));

        boolean empty = items.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvExpenses.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ---------- Adapter callbacks ----------

    @Override
    public void onItemClick(Expense expense) {
        edit(expense);
    }

    @Override
    public void onMenuAction(int id, Expense expense) {
        // Note: if/else is used (not switch) because R.id values are not constants in new Android Studio
        if (id == R.id.ctx_edit) {
            edit(expense);
        } else if (id == R.id.ctx_delete) {
            confirmDelete(expense);
        } else if (id == R.id.pop_details) {
            showDetails(expense);
        } else if (id == R.id.pop_share) {
            share(expense);
        } else if (id == R.id.pop_duplicate) {
            duplicate(expense);
        }
    }

    private void edit(Expense e) {
        Intent intent = new Intent(requireContext(), AddExpenseActivity.class);
        intent.putExtra(Constants.EXTRA_EXPENSE_ID, e.id);
        startActivity(intent);
    }

    private void confirmDelete(Expense e) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    db.deleteExpense(e.id);
                    Toast.makeText(requireContext(), R.string.msg_deleted, Toast.LENGTH_SHORT).show();
                    load();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void showDetails(Expense e) {
        String note = (e.note == null || e.note.isEmpty()) ? "-" : e.note;
        String message = getString(R.string.expense_details_format,
                e.category, e.date, ExpenseDb.money(e.amount), note);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(e.title)
                .setMessage(message)
                .setPositiveButton(R.string.btn_ok, null)
                .show();
    }

    private void share(Expense e) {
        String text = getString(R.string.expense_share_format,
                e.title, ExpenseDb.money(e.amount), e.category, e.date);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
    }

    private void duplicate(Expense e) {
        db.addExpense(e.title, e.amount, e.category, ExpenseDb.today(), e.note);
        Toast.makeText(requireContext(), R.string.msg_duplicated, Toast.LENGTH_SHORT).show();
        load();
    }
}