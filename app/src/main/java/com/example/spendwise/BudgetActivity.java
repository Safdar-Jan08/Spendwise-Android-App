package com.example.spendwise;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

public class BudgetActivity extends AppCompatActivity {

    private ExpenseDb db;
    private TextInputLayout tilBudget;
    private TextInputEditText etBudget;
    private TextView tvStatus, tvRemaining;
    private LinearProgressIndicator progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        db = new ExpenseDb(this);
        tilBudget = findViewById(R.id.tilBudget);
        etBudget = findViewById(R.id.etBudget);
        tvStatus = findViewById(R.id.tvBudgetStatus);
        tvRemaining = findViewById(R.id.tvBudgetRemaining);
        progress = findViewById(R.id.progressBudget);

        double saved = db.getBudget();
        if (saved > 0) {
            etBudget.setText(String.format(Locale.US, "%.0f", saved));
        }

        etBudget.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tilBudget.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btnSaveBudget).setOnClickListener(v -> saveBudget());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        refresh();
    }

    private void saveBudget() {
        tilBudget.setError(null);
        String text = ValidationUtils.textOf(etBudget);
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            tilBudget.setError(getString(R.string.error_budget_invalid));
            return;
        }
        if (value <= 0 || Double.isNaN(value) || Double.isInfinite(value)) {
            tilBudget.setError(getString(R.string.error_budget_invalid));
            return;
        }
        db.setBudget(value);
        Toast.makeText(this, R.string.msg_budget_saved, Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void refresh() {
        double spent = db.getMonthTotal(ExpenseDb.currentMonth());
        double budget = db.getBudget();

        if (budget <= 0) {
            tvStatus.setText(R.string.budget_not_set);
            tvRemaining.setText(getString(R.string.spent_this_month, ExpenseDb.money(spent)));
            progress.setProgress(0);
            return;
        }

        int percent = (int) Math.min(100, Math.round(spent / budget * 100));
        progress.setProgress(percent);
        tvStatus.setText(getString(R.string.spent_with_budget, ExpenseDb.money(spent), ExpenseDb.money(budget)));

        double remaining = budget - spent;
        boolean over = remaining < 0;
        progress.setIndicatorColor(ContextCompat.getColor(this, over ? R.color.error : R.color.primary));
        if (over) {
            tvRemaining.setText(getString(R.string.over_budget, ExpenseDb.money(-remaining)));
        } else {
            tvRemaining.setText(getString(R.string.remaining_budget, ExpenseDb.money(remaining), percent));
        }
    }
}