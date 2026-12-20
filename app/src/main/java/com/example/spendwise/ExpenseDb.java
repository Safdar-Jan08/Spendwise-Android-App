package com.example.spendwise;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ExpenseDb extends SQLiteOpenHelper {

    private static final String DB_NAME = "spendwise.db";
    private static final int DB_VERSION = 1;
    private static final String BUDGET_PREFS = "spendwise_budget";
    private static final String KEY_BUDGET = "monthly_budget";
    private static final String KEY_SORT = "sort_mode";

    public static final int SORT_NEWEST = 0;
    public static final int SORT_OLDEST = 1;
    public static final int SORT_HIGHEST = 2;
    public static final int SORT_LOWEST = 3;

    private final Context appContext;

    public ExpenseDb(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
        appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE expenses (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, amount REAL NOT NULL, category TEXT NOT NULL, "
                + "date TEXT NOT NULL, note TEXT)");
        db.execSQL("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL UNIQUE)");

        String[] defaults = {"Food", "Transport", "Books", "Rent", "Entertainment", "Other"};
        for (String name : defaults) {
            ContentValues v = new ContentValues();
            v.put("name", name);
            db.insert("categories", null, v);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS expenses");
        db.execSQL("DROP TABLE IF EXISTS categories");
        onCreate(db);
    }

    // ---------- Helpers ----------

    /** Returns the current month like "2026-12". */
    public static String currentMonth() {
        return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    }

    /** Returns today's date like "2026-12-03". */
    public static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }

    /** Formats a number like 12,450 */
    public static String money(double value) {
        return String.format(Locale.US, "%,.0f", value);
    }

    // ---------- Expenses ----------

    public long addExpense(String title, double amount, String category, String date, String note) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("amount", amount);
        v.put("category", category);
        v.put("date", date);
        v.put("note", note);
        return getWritableDatabase().insert("expenses", null, v);
    }

    public void updateExpense(long id, String title, double amount, String category,
                              String date, String note) {
        ContentValues v = new ContentValues();
        v.put("title", title);
        v.put("amount", amount);
        v.put("category", category);
        v.put("date", date);
        v.put("note", note);
        getWritableDatabase().update("expenses", v, "id = ?", new String[]{String.valueOf(id)});
    }

    public Expense getExpense(long id) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, title, amount, category, date, note FROM expenses WHERE id = ?",
                new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) {
                return new Expense(c.getLong(0), c.getString(1), c.getDouble(2),
                        c.getString(3), c.getString(4), c.getString(5));
            }
        }
        return null;
    }

    public List<Expense> getAllExpenses() {
        return getAllExpenses(SORT_NEWEST);
    }

    public List<Expense> getAllExpenses(int sortMode) {
        String order;
        if (sortMode == SORT_OLDEST) {
            order = "date ASC, id ASC";
        } else if (sortMode == SORT_HIGHEST) {
            order = "amount DESC, id DESC";
        } else if (sortMode == SORT_LOWEST) {
            order = "amount ASC, id ASC";
        } else {
            order = "date DESC, id DESC";
        }

        List<Expense> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, title, amount, category, date, note FROM expenses ORDER BY " + order,
                null)) {
            while (c.moveToNext()) {
                list.add(new Expense(c.getLong(0), c.getString(1), c.getDouble(2),
                        c.getString(3), c.getString(4), c.getString(5)));
            }
        }
        return list;
    }

    public void deleteExpense(long id) {
        getWritableDatabase().delete("expenses", "id = ?", new String[]{String.valueOf(id)});
    }

    /** Total spent in a month. monthPrefix example: "2026-12" */
    public double getMonthTotal(String monthPrefix) {
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT SUM(amount) FROM expenses WHERE date LIKE ?",
                new String[]{monthPrefix + "%"})) {
            if (c.moveToFirst()) return c.getDouble(0);
        }
        return 0;
    }

    /** Category -> total for a month, biggest first. */
    public Map<String, Double> getMonthTotalsByCategory(String monthPrefix) {
        Map<String, Double> map = new LinkedHashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT category, SUM(amount) FROM expenses WHERE date LIKE ? "
                        + "GROUP BY category ORDER BY SUM(amount) DESC",
                new String[]{monthPrefix + "%"})) {
            while (c.moveToNext()) {
                map.put(c.getString(0), c.getDouble(1));
            }
        }
        return map;
    }

    // ---------- Categories ----------

    public List<String> getCategories() {
        List<String> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT name FROM categories ORDER BY name COLLATE NOCASE", null)) {
            while (c.moveToNext()) {
                list.add(c.getString(0));
            }
        }
        return list;
    }

    public boolean addCategory(String name) {
        if (name == null || name.trim().isEmpty()) return false;
        ContentValues v = new ContentValues();
        v.put("name", name.trim());
        return getWritableDatabase().insertWithOnConflict("categories", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    public void deleteCategory(String name) {
        getWritableDatabase().delete("categories", "name = ?", new String[]{name});
    }

    // ---------- Budget ----------

    public double getBudget() {
        SharedPreferences p = appContext.getSharedPreferences(BUDGET_PREFS, Context.MODE_PRIVATE);
        return p.getFloat(KEY_BUDGET, 0f);
    }

    public void setBudget(double amount) {
        appContext.getSharedPreferences(BUDGET_PREFS, Context.MODE_PRIVATE)
                .edit().putFloat(KEY_BUDGET, (float) amount).apply();
    }

    // ---------- Sort preference (used by the Options menu) ----------

    public int getSortMode() {
        return appContext.getSharedPreferences(BUDGET_PREFS, Context.MODE_PRIVATE)
                .getInt(KEY_SORT, SORT_NEWEST);
    }

    public void setSortMode(int mode) {
        appContext.getSharedPreferences(BUDGET_PREFS, Context.MODE_PRIVATE)
                .edit().putInt(KEY_SORT, mode).apply();
    }
}