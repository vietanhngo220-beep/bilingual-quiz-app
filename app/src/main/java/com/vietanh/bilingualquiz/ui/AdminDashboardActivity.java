package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.StatisticsRepository;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Local demo administration. Each new Activity instance starts locked. */
public class AdminDashboardActivity extends Activity {
    private static final String PIN_SALT = "pin_salt";
    private static final String PIN_HASH = "pin_hash";

    private boolean vi;
    private SharedPreferences settings;
    private TextView metrics;
    private int grade;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        vi = LanguageSettings.isVietnamese(this);
        settings = getSharedPreferences("admin_demo", MODE_PRIVATE);
        showPinForm();
    }

    private void showPinForm() {
        boolean setup = !settings.contains(PIN_HASH);
        LinearLayout screen = AppUi.screen(this, label("Quản trị", "Admin"), true);
        LinearLayout card = AppUi.card(this);
        AppUi.add(screen, card, 16);
        AppUi.add(card, AppUi.text(this, setup
                ? label("Tạo PIN quản trị cho thiết bị này", "Set an admin PIN for this device")
                : label("Nhập PIN quản trị", "Enter the admin PIN"), 18, AppUi.TEXT, true), 0);
        EditText pin = pinInput(label("PIN (6–12 chữ số)", "PIN (6–12 digits)"));
        AppUi.add(card, pin, 12);
        EditText confirmation = pinInput(label("Nhập lại PIN", "Confirm PIN"));
        if (setup) AppUi.add(card, confirmation, 8);
        Button submit = AppUi.button(this, setup ? label("Tạo PIN", "Set PIN")
                : label("Mở quản trị", "Unlock admin"), true);
        AppUi.add(card, submit, 16);
        submit.setOnClickListener(view -> {
            String value = pin.getText().toString();
            if (!value.matches("[0-9]{6,12}")) {
                pin.setError(label("Nhập từ 6 đến 12 chữ số.", "Enter 6 to 12 digits."));
                return;
            }
            if (setup && !value.contentEquals(confirmation.getText())) {
                confirmation.setError(label("PIN nhập lại chưa khớp.", "The PINs do not match."));
                return;
            }
            try {
                if (setup ? savePin(value) : verifyPin(value)) {
                    android.view.inputmethod.InputMethodManager keyboard =
                            getSystemService(android.view.inputmethod.InputMethodManager.class);
                    if (keyboard != null) keyboard.hideSoftInputFromWindow(pin.getWindowToken(), 0);
                    showDashboard();
                } else {
                    pin.setError(setup ? label("Không lưu được PIN.", "Could not save the PIN.")
                            : label("PIN chưa đúng.", "Incorrect PIN."));
                }
            } catch (GeneralSecurityException | IllegalArgumentException error) {
                Log.e("AdminDashboard", "PIN operation failed", error);
                pin.setError(label("Không đọc hoặc lưu được PIN.", "Could not read or save the PIN."));
            }
        });
    }

    private EditText pinInput(String hint) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setTextColor(AppUi.TEXT);
        field.setHintTextColor(AppUi.MUTED);
        field.setSingleLine(true);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(12)});
        field.setSaveEnabled(false);
        return field;
    }

    private boolean savePin(String pin) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return settings.edit().putString(PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(PIN_HASH, Base64.encodeToString(derivePin(pin, salt), Base64.NO_WRAP))
                .commit();
    }

    private boolean verifyPin(String pin) throws GeneralSecurityException {
        byte[] salt = Base64.decode(settings.getString(PIN_SALT, ""), Base64.NO_WRAP);
        byte[] expected = Base64.decode(settings.getString(PIN_HASH, ""), Base64.NO_WRAP);
        return MessageDigest.isEqual(expected, derivePin(pin, salt));
    }

    private byte[] derivePin(String pin, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, 210_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    private void showDashboard() {
        LinearLayout screen = AppUi.screen(this, label("Tổng quan quản trị", "Admin overview"), true);
        LinearLayout card = AppUi.card(this);
        AppUi.add(screen, card, 16);
        String[] grades = new String[13];
        grades[0] = label("Tất cả lớp", "All grades");
        for (int i = 1; i < grades.length; i++) grades[i] = label("Lớp ", "Grade ") + i;
        Spinner filter = new Spinner(this);
        filter.setContentDescription(label("Lọc theo lớp", "Filter by grade"));
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, grades) {
            @Override
            public View getView(int position, View recycled, ViewGroup parent) {
                TextView view = (TextView) super.getView(position, recycled, parent);
                view.setTextColor(AppUi.TEXT);
                return view;
            }

            @Override
            public View getDropDownView(int position, View recycled, ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, recycled, parent);
                view.setTextColor(AppUi.TEXT);
                view.setBackgroundColor(AppUi.SURFACE);
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        filter.setAdapter(adapter);
        filter.setPopupBackgroundDrawable(AppUi.background(this, AppUi.SURFACE, 12));
        filter.setBackgroundTintList(ColorStateList.valueOf(AppUi.MUTED));
        AppUi.add(card, filter, 0);
        metrics = AppUi.text(this, "", 17, AppUi.TEXT, false);
        metrics.setLineSpacing(AppUi.dp(this, 8), 1);
        AppUi.add(card, metrics, 16);
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                grade = position;
                refresh();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        Button lock = AppUi.button(this, label("Khóa quản trị", "Lock admin"), false);
        lock.setOnClickListener(view -> finish());
        AppUi.add(screen, lock, 16);
        refresh();
    }

    private void refresh() {
        try {
            StatisticsRepository.Summary summary = new StatisticsRepository(this).getAdminSummary(grade);
            String text = line("Lượt luyện tập", "Practice attempts", summary.practice)
                    + "\n" + line("Lượt thi thử", "Mock exam attempts", summary.exams)
                    + "\n" + line("Lượt cũ chưa phân loại", "Unclassified legacy attempts", summary.legacy)
                    + "\n" + line("Điểm trung bình /10", "Average score /10", number(summary.average))
                    + "\n" + line("Tỷ lệ đúng trên tổng số câu giao", "Accuracy across assigned questions",
                            number(summary.accuracy) + "%")
                    + "\n" + line("Câu sai còn cần ôn", "Wrong questions to revisit", summary.pendingWrong);
            if (summary.practice + summary.exams + summary.legacy == 0) {
                text += "\n\n" + label("Chưa có lượt làm bài cho bộ lọc này.",
                        "No attempts match this filter.");
            }
            metrics.setText(text);
        } catch (SQLiteException error) {
            Log.e("AdminDashboard", "Cannot load statistics", error);
            metrics.setText(label("Không đọc được dữ liệu thống kê.", "Could not load statistics."));
        }
    }

    private String number(double value) {
        return String.format(vi ? Locale.forLanguageTag("vi-VN") : Locale.US, "%.1f", value);
    }

    private String line(String vietnamese, String english, Object value) {
        return label(vietnamese, english) + ": " + value;
    }

    private String label(String vietnamese, String english) {
        return vi ? vietnamese : english;
    }
}
