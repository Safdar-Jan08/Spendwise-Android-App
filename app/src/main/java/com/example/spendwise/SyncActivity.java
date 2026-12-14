package com.example.spendwise;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;

public class SyncActivity extends AppCompatActivity {

    private ExpenseDb db;
    private UserStore store;
    private TextView tvConn, tvLast, tvLocal, tvStatus;
    private LinearProgressIndicator progress;
    private MaterialButton btnUpload, btnDownload;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sync);

        db = new ExpenseDb(this);
        store = new UserStore(this);

        tvConn = findViewById(R.id.tvConn);
        tvLast = findViewById(R.id.tvLast);
        tvLocal = findViewById(R.id.tvLocal);
        tvStatus = findViewById(R.id.tvStatus);
        progress = findViewById(R.id.progressSync);
        btnUpload = findViewById(R.id.btnUpload);
        btnDownload = findViewById(R.id.btnDownload);

        btnUpload.setOnClickListener(v -> runSync(true));
        btnDownload.setOnClickListener(v -> runSync(false));
        findViewById(R.id.btnTestAlert).setOnClickListener(v ->
                NotificationHelper.show(this, "SpendWise alert",
                        "This is a test notification from SpendWise."));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshInfo();
    }

    private void refreshInfo() {
        tvConn.setText(ApiClient.isOnline(this)
                ? "Connection: Online"
                : "Connection: Offline (working from local data)");
        tvLast.setText("Last sync: " + CloudSync.lastSyncText(this));
        tvLocal.setText("On this device: " + db.getAllExpenses().size() + " expenses, "
                + db.getCategories().size() + " categories");
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnUpload.setEnabled(!busy);
        btnDownload.setEnabled(!busy);
    }

    private void runSync(boolean upload) {
        refreshInfo();

        if (!CloudSync.isConfigured()) {
            tvStatus.setText("Open CloudSync.java and paste your Firebase address in FIREBASE_URL.");
            return;
        }
        if (!ApiClient.isOnline(this)) {
            tvStatus.setText("You are offline. Your data is safe on this device. Try again when online.");
            return;
        }

        setBusy(true);
        tvStatus.setText(upload ? "Uploading..." : "Downloading...");

        CloudSync.Result callback = (ok, message) -> {
            if (isFinishing() || isDestroyed()) return;
            setBusy(false);
            tvStatus.setText(message);
            refreshInfo();
            if (ok) NotificationHelper.show(this, "SpendWise sync", message);
        };

        if (upload) {
            CloudSync.upload(this, db, store, callback);
        } else {
            CloudSync.download(this, db, store, callback);
        }
    }
}