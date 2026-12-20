package com.example.spendwise;

import android.app.DatePickerDialog;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AddExpenseActivity extends AppCompatActivity {

    private TextInputLayout tilTitle, tilAmount;
    private TextInputEditText etTitle, etAmount, etDate, etNote;
    private Spinner spCategory;
    private ExpenseDb db;
    private long editId = -1;           // -1 = adding a new expense

    private final Calendar calendar = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private final ActivityResultLauncher<String> pickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) processReceiptImage(uri);
            });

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

        MaterialButton btnScan = findViewById(R.id.btnScan);
        if (btnScan != null) {
            btnScan.setOnClickListener(v -> pickerLauncher.launch("image/*"));
        }

        etDate.setOnClickListener(v -> showDatePicker());
        btnSave.setOnClickListener(v -> saveExpense());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
    }

    private void processReceiptImage(Uri uri) {
        Toast.makeText(this, R.string.msg_scanning_receipt, Toast.LENGTH_SHORT).show();
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image)
                    .addOnSuccessListener(visionText -> parseReceiptText(visionText.getText()))
                    .addOnFailureListener(e -> Toast.makeText(this, R.string.msg_ai_failed, Toast.LENGTH_SHORT).show());
        } catch (Exception e) {
            Toast.makeText(this, R.string.msg_ai_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void parseReceiptText(String fullText) {
        if (fullText == null || fullText.trim().isEmpty()) {
            Toast.makeText(this, R.string.msg_ai_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        String[] lines = fullText.split("\n");
        String detectedTitle = "";
        double detectedAmount = 0.0;

        for (String l : lines) {
            String line = l.trim();
            if (line.length() >= 3 && !line.matches(".*\\d{5,}.*")) {
                detectedTitle = line;
                break;
            }
        }

        Pattern pattern = Pattern.compile("(\\d+[.,]\\d{2})|(\\b\\d{2,6}\\b)");
        Matcher matcher = pattern.matcher(fullText);
        while (matcher.find()) {
            try {
                String valStr = matcher.group().replace(",", "");
                double val = Double.parseDouble(valStr);
                if (val > detectedAmount && val < 1000000) {
                    detectedAmount = val;
                }
            } catch (Exception ignored) { }
        }

        if (!detectedTitle.isEmpty()) {
            etTitle.setText(detectedTitle);
        }
        if (detectedAmount > 0) {
            etAmount.setText(detectedAmount == Math.floor(detectedAmount)
                    ? String.valueOf((long) detectedAmount) : String.valueOf(detectedAmount));
        }

        if (!detectedTitle.isEmpty() || detectedAmount > 0) {
            Toast.makeText(this, getString(R.string.msg_ai_success,
                    detectedTitle.isEmpty() ? "Receipt" : detectedTitle,
                    ExpenseDb.money(detectedAmount)), Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, R.string.msg_ai_failed, Toast.LENGTH_SHORT).show();
        }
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