package com.example.spendwise;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Map;

public class SummaryFragment extends Fragment {

    private ExpenseDb db;
    private TextView tvSpent, tvRemaining, tvEmpty;
    private LinearProgressIndicator progress;
    private LinearLayout container;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_summary, parent, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        db = new ExpenseDb(requireContext());
        tvSpent = view.findViewById(R.id.tvSumSpent);
        tvRemaining = view.findViewById(R.id.tvSumRemaining);
        tvEmpty = view.findViewById(R.id.tvSumEmpty);
        progress = view.findViewById(R.id.progressSummary);
        container = view.findViewById(R.id.containerSummary);
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        String month = ExpenseDb.currentMonth();
        double spent = db.getMonthTotal(month);
        double budget = db.getBudget();

        if (budget > 0) {
            tvSpent.setText(getString(R.string.spent_with_budget, ExpenseDb.money(spent), ExpenseDb.money(budget)));
            progress.setProgress((int) Math.min(100, Math.round(spent / budget * 100)));
            double remaining = budget - spent;
            tvRemaining.setText(remaining >= 0
                    ? getString(R.string.remaining_simple, ExpenseDb.money(remaining))
                    : getString(R.string.over_budget_simple, ExpenseDb.money(-remaining)));
        } else {
            tvSpent.setText(getString(R.string.spent_no_budget, ExpenseDb.money(spent)));
            progress.setProgress(0);
            tvRemaining.setText(R.string.budget_not_set);
        }

        container.removeAllViews();
        Map<String, Double> data = db.getMonthTotalsByCategory(month);

        if (data.isEmpty() || spent <= 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        tvEmpty.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (Map.Entry<String, Double> entry : data.entrySet()) {
            View row = inflater.inflate(R.layout.item_report_row, container, false);
            int percent = (int) Math.round(entry.getValue() / spent * 100);

            ((TextView) row.findViewById(R.id.tvCatName)).setText(entry.getKey());
            ((TextView) row.findViewById(R.id.tvCatAmount))
                    .setText(getString(R.string.category_amount_format, ExpenseDb.money(entry.getValue()), percent));
            ((LinearProgressIndicator) row.findViewById(R.id.pbCat)).setProgress(percent);

            container.addView(row);
        }
    }
}