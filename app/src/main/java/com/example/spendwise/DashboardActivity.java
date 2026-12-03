package com.example.spendwise;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.progressindicator.LinearProgressIndicator;

public class DashboardActivity extends AppCompatActivity {

    private ExpenseDb db;
    private TextView tvSpent;
    private LinearProgressIndicator progressBudget;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        UserStore store = new UserStore(this);
        db = new ExpenseDb(this);

        String name = store.getName().trim();
        String firstName = name.isEmpty() ? "User" : name.split("\\s+")[0];
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        tvGreeting.setText(getString(R.string.dashboard_greeting, firstName));

        tvSpent = findViewById(R.id.tvSpent);
        progressBudget = findViewById(R.id.progressBudget);

        openOnClick(R.id.cardAdd, AddExpenseActivity.class);
        openOnClick(R.id.cardHistory, HistoryActivity.class);
        openOnClick(R.id.cardBudget, BudgetActivity.class);
        openOnClick(R.id.cardReports, ReportsActivity.class);
        openOnClick(R.id.cardCategories, CategoriesActivity.class);
        openOnClick(R.id.cardProfile, ProfileActivity.class);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSummary();   // updates numbers when coming back from other screens
    }

    private void openOnClick(int cardId, Class<?> target) {
        findViewById(cardId).setOnClickListener(v ->
                startActivity(new Intent(DashboardActivity.this, target)));  // explicit Intent
    }

    private void refreshSummary() {
        double spent = db.getMonthTotal(ExpenseDb.currentMonth());
        double budget = db.getBudget();

        if (budget > 0) {
            tvSpent.setText(getString(R.string.spent_with_budget, ExpenseDb.money(spent), ExpenseDb.money(budget)));
            progressBudget.setProgress((int) Math.min(100, Math.round(spent / budget * 100)));
        } else {
            tvSpent.setText(getString(R.string.spent_no_budget, ExpenseDb.money(spent)));
            progressBudget.setProgress(0);
        }
    }
}