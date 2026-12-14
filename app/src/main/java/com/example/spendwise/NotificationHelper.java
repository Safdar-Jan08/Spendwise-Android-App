package com.example.spendwise;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

/** Call NotificationHelper.show(context, "Title", "Message") from anywhere in the app. */
public final class NotificationHelper {

    private static final String CHANNEL_ID = "spendwise_alerts";
    private static int nextId = 1;

    private NotificationHelper() { }

    @SuppressLint("MissingPermission")
    public static void show(Context context, String title, String message) {
        Context app = context.getApplicationContext();

        // Android 13+ needs the user's permission (asked in HomeActivity)
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "SpendWise alerts", NotificationManager.IMPORTANCE_DEFAULT);
            NotificationManager manager = app.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        Intent intent = new Intent(app, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(app, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManagerCompat.from(app).notify(nextId++, builder.build());
    }

    /** Warns at 80% of the monthly budget and when it is exceeded. */
    public static void checkBudget(Context context, ExpenseDb db) {
        double budget = db.getBudget();
        if (budget <= 0) return;

        double spent = db.getMonthTotal(ExpenseDb.currentMonth());
        int percent = (int) Math.round(spent / budget * 100);

        if (spent > budget) {
            show(context, "Budget exceeded",
                    "You are over your monthly budget by Rs. " + ExpenseDb.money(spent - budget) + ".");
        } else if (percent >= 80) {
            show(context, "Budget warning",
                    "You have used " + percent + "% of your monthly budget.");
        }
    }
}