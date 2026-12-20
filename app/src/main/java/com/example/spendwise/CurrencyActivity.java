package com.example.spendwise;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CurrencyActivity extends AppCompatActivity {

    // Free exchange-rate web service (no API key needed). Base currency: USD
    private static final String RATES_URL = "https://open.er-api.com/v6/latest/USD";
    private static final String PREFS = "spendwise_rates";
    private static final String KEY_BODY = "body";
    private static final String KEY_TIME = "time";
    private static final String[] CODES = {"USD", "EUR", "GBP", "SAR", "AED", "CAD"};

    private TextInputLayout tilConvert;
    private TextInputEditText etConvert;
    private TextView tvStatus;
    private LinearProgressIndicator progress;
    private LinearLayout container;
    private SharedPreferences prefs;
    private JSONObject rates;       // null until rates are loaded (live or saved)

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_currency);

        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        tilConvert = findViewById(R.id.tilConvert);
        etConvert = findViewById(R.id.etConvert);
        tvStatus = findViewById(R.id.tvRatesStatus);
        progress = findViewById(R.id.progressRates);
        container = findViewById(R.id.containerRates);

        // Start with this month's spending
        ExpenseDb db = new ExpenseDb(this);
        double spent = db.getMonthTotal(ExpenseDb.currentMonth());
        db.close();
        etConvert.setText(spent > 0 ? String.valueOf(Math.round(spent)) : "1000");

        findViewById(R.id.btnConvert).setOnClickListener(v -> showConversions());
        findViewById(R.id.btnRefreshRates).setOnClickListener(v -> loadRates());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        loadRates();
    }

    private void loadRates() {
        if (!ApiClient.isOnline(this)) {
            useSaved("You are offline.");
            return;
        }

        progress.setVisibility(View.VISIBLE);
        tvStatus.setText("Loading live rates...");

        ApiClient.get(RATES_URL, new ApiClient.Callback() {
            @Override
            public void onSuccess(String body) {
                if (isFinishing() || isDestroyed()) return;
                progress.setVisibility(View.GONE);
                if (parseRates(body)) {
                    prefs.edit().putString(KEY_BODY, body)
                            .putLong(KEY_TIME, System.currentTimeMillis()).apply();
                    tvStatus.setText("Live rates updated just now.");
                    showConversions();
                } else {
                    useSaved("Unexpected response from server.");
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                progress.setVisibility(View.GONE);
                useSaved("Could not reach server (" + message + ").");
            }
        });
    }

    /** Offline support: fall back to the last rates saved in SharedPreferences. */
    private void useSaved(String reason) {
        String saved = prefs.getString(KEY_BODY, null);
        if (saved != null && parseRates(saved)) {
            String when = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                    .format(new Date(prefs.getLong(KEY_TIME, 0L)));
            tvStatus.setText(reason + " Showing saved rates from " + when + ".");
            showConversions();
        } else {
            tvStatus.setText(reason + " No saved rates yet. Connect to the internet once.");
        }
    }

    private boolean parseRates(String body) {
        try {
            JSONObject root = new JSONObject(body);
            JSONObject r = root.getJSONObject("rates");
            if (!r.has("PKR")) return false;
            rates = r;
            return true;
        } catch (JSONException e) {
            return false;
        }
    }

    private void showConversions() {
        if (rates == null) return;
        tilConvert.setError(null);

        double amount;
        try {
            amount = Double.parseDouble(ValidationUtils.textOf(etConvert));
        } catch (NumberFormatException e) {
            tilConvert.setError(getString(R.string.error_amount_invalid));
            return;
        }
        if (amount <= 0) {
            tilConvert.setError(getString(R.string.error_amount_invalid));
            return;
        }

        double usd = amount / rates.optDouble("PKR");
        container.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);

        for (String code : CODES) {
            if (!rates.has(code)) continue;
            double value = usd * rates.optDouble(code);
            View row = inflater.inflate(R.layout.item_rate_row, container, false);
            ((TextView) row.findViewById(R.id.tvRateCode)).setText(code);
            ((TextView) row.findViewById(R.id.tvRateValue))
                    .setText(String.format(Locale.US, "%,.2f", value));
            container.addView(row);
        }
    }
}