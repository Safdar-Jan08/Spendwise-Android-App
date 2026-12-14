package com.example.spendwise;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Syncs local SQLite data with a Firebase Realtime Database through its REST API. */
public final class CloudSync {

    // PASTE YOUR OWN FIREBASE ADDRESS HERE (from Step 1), no "/" at the end
    public static final String FIREBASE_URL = "https://YOUR-PROJECT-default-rtdb.firebaseio.com";

    private static final String PREFS = "spendwise_sync";
    private static final String KEY_LAST = "last_sync";

    public interface Result {
        void done(boolean ok, String message);
    }

    private CloudSync() { }

    public static boolean isConfigured() {
        return !FIREBASE_URL.contains("YOUR-PROJECT");
    }

    /** One cloud folder per user, e.g. /users/student_uni_edu.json */
    private static String userUrl(UserStore store) {
        String base = FIREBASE_URL.endsWith("https://spendwise-b8bcb-default-rtdb.firebaseio.com")
                ? FIREBASE_URL.substring(0, FIREBASE_URL.length() - 1) : FIREBASE_URL;
        String key = store.getEmail().toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "_");
        return base + "/users/" + key + ".json";
    }

    public static String lastSyncText(Context context) {
        long time = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST, 0L);
        if (time == 0L) return "never";
        return new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date(time));
    }

    private static void markSynced(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putLong(KEY_LAST, System.currentTimeMillis()).apply();
    }

    private static String signature(String title, double amount, String category, String date) {
        return title.trim().toLowerCase(Locale.US) + "|" + String.format(Locale.US, "%.2f", amount)
                + "|" + category.trim().toLowerCase(Locale.US) + "|" + date;
    }

    // ---------------- UPLOAD: local -> cloud ----------------

    public static void upload(Context context, ExpenseDb db, UserStore store, final Result result) {
        final Context app = context.getApplicationContext();
        final List<Expense> list = db.getAllExpenses();
        String json;

        try {
            JSONObject expenses = new JSONObject();
            for (Expense e : list) {
                JSONObject o = new JSONObject();
                o.put("title", e.title);
                o.put("amount", e.amount);
                o.put("category", e.category);
                o.put("date", e.date);
                o.put("note", e.note == null ? "" : e.note);
                expenses.put("e" + e.id, o);
            }

            JSONArray categories = new JSONArray();
            for (String c : db.getCategories()) categories.put(c);

            JSONObject root = new JSONObject();
            root.put("name", store.getName());
            root.put("expenses", expenses);
            root.put("categories", categories);
            root.put("budget", db.getBudget());
            root.put("updatedAt", System.currentTimeMillis());
            json = root.toString();
        } catch (JSONException ex) {
            result.done(false, "Could not prepare data: " + ex.getMessage());
            return;
        }

        ApiClient.put(userUrl(store), json, new ApiClient.Callback() {
            @Override
            public void onSuccess(String body) {
                markSynced(app);
                result.done(true, "Uploaded " + list.size() + " expenses to the cloud.");
            }

            @Override
            public void onError(String message) {
                result.done(false, "Upload failed: " + message);
            }
        });
    }

    // ---------------- DOWNLOAD: cloud -> local (merge, no duplicates) ----------------

    public static void download(Context context, final ExpenseDb db, UserStore store,
                                final Result result) {
        final Context app = context.getApplicationContext();

        ApiClient.get(userUrl(store), new ApiClient.Callback() {
            @Override
            public void onSuccess(String body) {
                String text = body.trim();
                if (text.isEmpty() || text.equals("null")) {
                    result.done(false, "No cloud backup found yet. Upload first.");
                    return;
                }

                try {
                    JSONObject root = new JSONObject(text);

                    Set<String> known = new HashSet<>();
                    for (Expense e : db.getAllExpenses()) {
                        known.add(signature(e.title, e.amount, e.category, e.date));
                    }

                    int added = 0;
                    JSONObject expenses = root.optJSONObject("expenses");
                    if (expenses != null) {
                        Iterator<String> keys = expenses.keys();
                        while (keys.hasNext()) {
                            JSONObject o = expenses.optJSONObject(keys.next());
                            if (o == null) continue;

                            String title = o.optString("title");
                            double amount = o.optDouble("amount");
                            String category = o.optString("category");
                            String date = o.optString("date");
                            String note = o.optString("note");

                            if (title.isEmpty() || Double.isNaN(amount) || date.isEmpty()) continue;
                            if (category.isEmpty()) category = "Other";

                            if (known.add(signature(title, amount, category, date))) {
                                db.addExpense(title, amount, category, date, note);
                                added++;
                            }
                        }
                    }

                    JSONArray cats = root.optJSONArray("categories");
                    if (cats != null) {
                        for (int i = 0; i < cats.length(); i++) {
                            String name = cats.optString(i);
                            if (!name.isEmpty()) db.addCategory(name);   // duplicates are ignored
                        }
                    }

                    double cloudBudget = root.optDouble("budget", 0);
                    if (cloudBudget > 0 && db.getBudget() <= 0) db.setBudget(cloudBudget);

                    markSynced(app);
                    result.done(true, "Download complete. " + added + " new expenses added from the cloud.");
                } catch (JSONException ex) {
                    result.done(false, "Cloud data could not be read: " + ex.getMessage());
                }
            }

            @Override
            public void onError(String message) {
                result.done(false, "Download failed: " + message);
            }
        });
    }
}