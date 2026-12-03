package com.example.spendwise;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class CategoriesActivity extends AppCompatActivity {

    private ExpenseDb db;
    private TextInputLayout tilCategory;
    private TextInputEditText etCategory;
    private ArrayAdapter<String> adapter;
    private final List<String> categories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        db = new ExpenseDb(this);
        tilCategory = findViewById(R.id.tilCategory);
        etCategory = findViewById(R.id.etCategory);
        ListView lv = findViewById(R.id.lvCategories);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, categories);
        lv.setAdapter(adapter);

        etCategory.addTextChangedListener(new ValidationUtils.SimpleTextWatcher(tilCategory));

        lv.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(categories.get(position));
            return true;
        });

        findViewById(R.id.btnAddCategory).setOnClickListener(v -> addCategory());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        reload();
    }

    private void reload() {
        categories.clear();
        categories.addAll(db.getCategories());
        adapter.notifyDataSetChanged();
    }

    private void addCategory() {
        tilCategory.setError(null);
        String name = ValidationUtils.textOf(etCategory);

        if (name.isEmpty()) {
            tilCategory.setError(getString(R.string.error_category_required));
            return;
        }
        for (String existing : categories) {
            if (existing.equalsIgnoreCase(name)) {
                tilCategory.setError(getString(R.string.error_category_exists));
                return;
            }
        }
        db.addCategory(name);
        etCategory.setText("");
        reload();
    }

    private void confirmDelete(String name) {
        if (categories.size() <= 1) {
            tilCategory.setError(getString(R.string.error_last_category));
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.category_delete_title, name))
                .setMessage(R.string.delete_message)
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    db.deleteCategory(name);
                    reload();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}