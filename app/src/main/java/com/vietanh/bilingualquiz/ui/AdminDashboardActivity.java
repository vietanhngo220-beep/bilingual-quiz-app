package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.app.AlertDialog;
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
    private LinearLayout metrics;
    private int grade;
    private static boolean unlocked;

    static boolean isUnlocked() { return unlocked; }

    @Override protected void onDestroy() {
        unlocked = false;
        super.onDestroy();
    }

    @Override protected void onResume() {
        super.onResume();
        if (metrics == null) return;
        if (vi != LanguageSettings.isVietnamese(this)) {
            vi = !vi;
            showDashboard();
        } else {
            refresh();
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        vi = LanguageSettings.isVietnamese(this);
        settings = getSharedPreferences("admin_demo", MODE_PRIVATE);
        showPinForm();
    }

    private void showPinForm() {
        boolean setup = !settings.contains(PIN_HASH);
        AppUi.screen(this, "Admin", true);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = AppUi.dp(this, 20);
        card.setPadding(pad, pad, pad, pad);
        TextView note = new TextView(this);
        note.setText(setup ? label("Tạo PIN quản trị cho thiết bị này", "Set an admin PIN for this device")
                : label("Nhập PIN quản trị", "Enter the admin PIN"));
        card.addView(note);
        EditText pin = pinInput(label("PIN (6–12 chữ số)", "PIN (6–12 digits)"));
        AppUi.add(card, pin, 12);
        EditText confirmation = pinInput(label("Nhập lại PIN", "Confirm PIN"));
        if (setup) AppUi.add(card, confirmation, 8);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(label("Xác thực Admin", "Admin Authentication"))
                .setView(card)
                .setNegativeButton(label("Hủy", "Cancel"), (d, which) -> finish())
                .setOnCancelListener(d -> finish())
                .setPositiveButton(setup ? label("Tạo PIN", "Set PIN") : label("Đăng nhập", "Login"), null)
                .show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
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
                    dialog.dismiss();
                    unlocked = true;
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
        LinearLayout screen = AppUi.screen(this, label("Dashboard thống kê", "Stats Dashboard"), true);
        LinearLayout modules = new LinearLayout(this);
        modules.setOrientation(LinearLayout.HORIZONTAL);
        for (Class<?> target : new Class<?>[]{AdminActivity.class, AdminExamConfigActivity.class}) {
            String name = target == AdminActivity.class ? label("Quản lý câu hỏi", "Questions")
                    : label("Cấu hình thi thử", "Mock Exam Config");
            Button module = AppUi.button(this, name, false);
            module.setTextSize(13);
            module.setOnClickListener(v -> startActivity(new android.content.Intent(this, target)));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
            params.setMargins(AppUi.dp(this, 4), 0, AppUi.dp(this, 4), 0);
            modules.addView(module, params);
        }
        AppUi.add(screen, modules, 0);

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
        filter.setSelection(grade);
        filter.setPopupBackgroundDrawable(AppUi.background(this, AppUi.SURFACE, 12));
        filter.setBackgroundTintList(ColorStateList.valueOf(AppUi.MUTED));
        AppUi.add(card, filter, 0);
        metrics = new LinearLayout(this);
        metrics.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(screen, metrics, 0);
        filter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (grade == position) return;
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
        metrics.removeAllViews();
        try {
            StatisticsRepository repo = new StatisticsRepository(this);
            StatisticsRepository.Summary s = repo.getSummary(grade);
            long[] counts = repo.attemptsByGrade();
            boolean empty = s.practice + s.exams + s.legacy == 0;
            if (empty) AppUi.add(metrics, AppUi.text(this, label("Chưa có lượt làm bài cho bộ lọc này.",
                    "No attempts for this selection."), 14, AppUi.MUTED, false), 12);
            LinearLayout attempts = row();
            tile(attempts, "✎", label("Lượt luyện tập", "Practice attempts"), "" + s.practice, 0xFF8AB4FF);
            tile(attempts, "◷", label("Lượt thi thử", "Mock exams"), "" + s.exams, 0xFFC5A1FF);
            LinearLayout scores = row();
            tile(scores, "★", label("Điểm trung bình", "Average score"),
                    s.total == 0 ? "—" : number(s.average) + "/10", 0xFFFFCD70);
            tile(scores, "✓", label("Tỷ lệ đúng", "Accuracy"),
                    s.total == 0 ? "—" : number(s.accuracy) + "%", AppUi.GREEN);
            LinearLayout other = row();
            tile(other, "↻", label("Câu cần ôn", "To revisit"), "" + s.pendingWrong, 0xFFFF998A);
            tile(other, "◴", label("Lượt cũ chưa phân loại", "Unclassified attempts"), "" + s.legacy, 0xFF77DAEB);
            chart(counts);
        } catch (SQLiteException error) {
            Log.e("AdminDashboard", "Cannot load statistics", error);
            AppUi.add(metrics, AppUi.text(this, label("Không đọc được dữ liệu thống kê.",
                    "Could not load statistics."), 15, AppUi.TEXT, false), 12);
        }
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        AppUi.add(metrics, row, 10);
        return row;
    }

    private void tile(LinearLayout row, String icon, String title, String value, int color) {
        LinearLayout card = AppUi.card(this);
        int pad = AppUi.dp(this, 12);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1);
        if (row.getChildCount() > 0) params.leftMargin = AppUi.dp(this, 10);
        row.addView(card, params);
        AppUi.add(card, AppUi.text(this, icon + "  " + title, 13, color, true), 0);
        AppUi.add(card, AppUi.text(this, value, 23, AppUi.TEXT, true), 5);
    }

    private void chart(long[] counts) {
        LinearLayout panel = AppUi.card(this);
        AppUi.add(metrics, panel, 14);
        AppUi.add(panel, AppUi.text(this, label("Lượt làm bài theo lớp", "Attempts by grade"),
                17, AppUi.TEXT, true), 0);
        AppUi.add(panel, AppUi.text(this, grade == 0 ? label("Tất cả lớp", "All grades")
                : label("Đang chọn lớp ", "Selected grade ") + grade + " · " + counts[grade - 1]
                + label(" lượt", " attempts"), 13, AppUi.MUTED, false), 4);
        long peak = 1;
        for (long count : counts) peak = Math.max(peak, count);
        LinearLayout bars = new LinearLayout(this);
        // Cho phép cuộn khi 12 cột vượt chiều rộng màn hình.
        android.widget.HorizontalScrollView scroll = new android.widget.HorizontalScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(bars);
        AppUi.add(panel, scroll, 12);
        for (int i = 0; i < counts.length; i++) {
            int index = i + 1;
            int accent = grade == index ? AppUi.GREEN : AppUi.BLUE;
            LinearLayout column = new LinearLayout(this);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            column.setContentDescription(label("Lớp ", "Grade ") + index + ": " + counts[i]);
            int width = Math.max(26, 10 * String.valueOf(counts[i]).length());
            int minWidth = Math.round(AppUi.dp(this, width) * getResources().getConfiguration().fontScale);
            bars.addView(column, new LinearLayout.LayoutParams(minWidth,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1));
            TextView count = AppUi.text(this, "" + counts[i], 11, AppUi.TEXT, true);
            count.setGravity(android.view.Gravity.CENTER);
            count.setSingleLine();
            count.setEllipsize(android.text.TextUtils.TruncateAt.END);
            AppUi.add(column, count, 0);
            View bar = new View(this);
            bar.setBackground(AppUi.background(this, counts[i] == 0 ? AppUi.BORDER : accent, 5));
            int height = counts[i] == 0 ? 2 : Math.max(5, Math.round(86f * counts[i] / peak));
            column.addView(bar, new LinearLayout.LayoutParams(AppUi.dp(this, 12), AppUi.dp(this, height)));
            TextView tick = AppUi.text(this, "" + index, 11, grade == index ? accent : AppUi.MUTED, true);
            tick.setGravity(android.view.Gravity.CENTER);
            AppUi.add(column, tick, 5);
        }
    }

    private String number(double value) {
        return String.format(vi ? Locale.forLanguageTag("vi-VN") : Locale.US, "%.1f", value);
    }

    private String label(String vietnamese, String english) {
        return vi ? vietnamese : english;
    }
}
