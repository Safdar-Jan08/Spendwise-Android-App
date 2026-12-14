package com.example.spendwise;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddExpenseActivity extends AppCompatActivity {

    private TextInputLayout tilTitle, tilAmount;
    private TextInputEditText etTitle, etAmount, etDate, etNote;
    private Spinner spCategory;
    private ExpenseDb db;
    private long editId = -1;           // -1 = adding a new expense

    private final Calendar calendar = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_expense);

        db = new ExpenseDb(this);
        editId = getIntent().getLongExtra(Constants.EXTRA_EXPENSE_ID, -1);

        tilTitle = findViewById(R.id.tilTitle);
        tilAmount = findViewById(R.id.tilAmount);
        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        etDate = findViewById(R.id.etDate);
        etNote = findViewById(R.id.etNote);
        spCategory = findViewById(R.id.spCategory);
        TextView tvFormTitle = findViewById(R.id.tvFormTitle);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        List<String> categories = db.getCategories();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCategory.setAdapter(adapter);

        etDate.setText(dateFormat.format(calendar.getTime()));

        if (editId != -1) {
            Expense e = db.getExpense(editId);
            if (e == null) {
                finish();
                return;
            }
            tvFormTitle.setText(R.string.edit_expense_title);
            btnSave.setText(R.string.btn_update);

            etTitle.setText(e.title);
            etAmount.setText(e.amount == Math.floor(e.amount)
                    ? String.valueOf((long) e.amount) : String.valueOf(e.amount));
            etDate.setText(e.date);
            etNote.setText(e.note == null ? "" : e.note);

            try {
                Date parsed = dateFormat.parse(e.date);
                if (parsed != null) calendar.setTime(parsed);
            } catch (ParseException ignored) {
                // keep today's date in the picker
            }

            int categoryPos = adapter.getPosition(e.category);
            if (categoryPos < 0) {                // category was deleted meanwhile
                adapter.add(e.category);
                categoryPos = adapter.getCount() - 1;
            }
            spCategory.setSelection(categoryPos);
        }

        etTitle.addTextChangedListener(new ValidationUtils.SimpleTextWatcher(tilTitle));
        etAmount.addTextChangedListener(new ValidationUtils.SimpleTextWatcher(tilAmount));

        etDate.setOnClickListener(v -> showDatePicker());
        btnSave.setOnClickListener(v -> saveExpense());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (view, year, month, day) -> {
            calendar.set(year, month, day);
            etDate.setText(dateFormat.format(calendar.getTime()));
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void saveExpense() {
        tilTitle.setError(null);
        tilAmount.setError(null);

        String title = ValidationUtils.textOf(etTitle);
        String amountText = ValidationUtils.textOf(etAmount);
        String date = ValidationUtils.textOf(etDate);
        String note = ValidationUtils.textOf(etNote);
        boolean valid = true;

        if (title.isEmpty()) {
            tilTitle.setError(getString(R.string.error_title_required));
            valid = false;
        }

        double amount = 0;
        if (amountText.isEmpty()) {
            tilAmount.setError(getString(R.string.error_amount_required));
            valid = false;
        } else {
            try {
                amount = Double.parseDouble(amountText);
                if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
                    tilAmount.setError(getString(R.string.error_amount_invalid));
                    valid = false;
                }
            } catch (NumberFormatException e) {
                tilAmount.setError(getString(R.string.error_amount_invalid));
                valid = false;
            }
        }

        if (!valid || spCategory.getSelectedItem() == null) return;

        String category = spCategory.getSelectedItem().toString();

        if (editId != -1) {
            db.updateExpense(editId, title, amount, category, date, note);
            Toast.makeText(this, R.string.msg_expense_updated, Toast.LENGTH_SHORT).show();
        } else {
            db.addExpense(title, amount, category, date, note);
            NotificationHelper.checkBudget(this, db);
            Toast.makeText(this, R.string.msg_expense_saved, Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}