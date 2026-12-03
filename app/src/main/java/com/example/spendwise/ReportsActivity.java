package com.example.spendwise;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Map;

public class ReportsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        ExpenseDb db = new ExpenseDb(this);
        String month = ExpenseDb.currentMonth();
        double total = db.getMonthTotal(month);
        Map<String, Double> data = db.getMonthTotalsByCategory(month);

        TextView tvTotal = findViewById(R.id.tvReportTotal);
        TextView tvEmpty = findViewById(R.id.tvReportEmpty);
        LinearLayout container = findViewById(R.id.containerReport);

        tvTotal.setText(getString(R.string.total_this_month, ExpenseDb.money(total)));

        if (data.isEmpty() || total <= 0) {
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Map.Entry<String, Double> entry : data.entrySet()) {
            View row = inflater.inflate(R.layout.item_report_row, container, false);
            int percent = (int) Math.round(entry.getValue() / total * 100);

            ((TextView) row.findViewById(R.id.tvCatName)).setText(entry.getKey());
            ((TextView) row.findViewById(R.id.tvCatAmount))
                    .setText(getString(R.string.category_amount_format, ExpenseDb.money(entry.getValue()), percent));
            ((LinearProgressIndicator) row.findViewById(R.id.pbCat)).setProgress(percent);

            container.addView(row);
        }
    }
}