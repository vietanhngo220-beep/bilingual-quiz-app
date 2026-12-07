package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.util.JsonQuestionValidator;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class AdminActivity extends Activity {
    private static final String PREF_NAME = "admin_prefs";
    private static final String PIN_KEY = "admin_pin";
    private static final String DEFAULT_PIN = "1234";

    private static final int REQ_IMPORT_JSON = 1001;
    private static final int REQ_EXPORT_JSON = 1002;

    private QuestionRepository repository;
    private LinearLayout listContainer;
    private LinearLayout gradeFilterRow;
    private EditText searchInput;
    private int currentGradeFilter = 0; // 0 = All

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new QuestionRepository(this);
        checkPinAndInit();
    }

    private void checkPinAndInit() {
        SharedPreferences prefs = getSharedPreferences(PREF_NAME, MODE_PRIVATE);
        String savedPin = prefs.getString(PIN_KEY, DEFAULT_PIN);

        boolean vi = LanguageSettings.isVietnamese(this);
        EditText pinInput = new EditText(this);
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pinInput.setHint(vi ? "Nhập mã PIN (mặc định 1234)" : "Enter PIN (default 1234)");

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = AppUi.dp(this, 20);
        container.setPadding(pad, pad, pad, pad);
        TextView note = AppUi.text(this, vi ? "Mã PIN mặc định là 1234 (cơ chế PIN demo cục bộ)." : "Default PIN is 1234 (local demo PIN mechanism).", 13, AppUi.MUTED, false);
        container.addView(note);
        container.addView(pinInput);

        new AlertDialog.Builder(this)
                .setTitle(vi ? "Xác thực Admin" : "Admin Authentication")
                .setView(container)
                .setCancelable(false)
                .setPositiveButton(vi ? "Đăng nhập" : "Login", (dialog, which) -> {
                    String entered = pinInput.getText().toString().trim();
                    if (savedPin.equals(entered)) {
                        setupAdminUi();
                    } else {
                        Toast.makeText(this, vi ? "Mã PIN không đúng!" : "Incorrect PIN!", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton(vi ? "Hủy" : "Cancel", (dialog, which) -> finish())
                .show();
    }

    private void setupAdminUi() {
        boolean vi = LanguageSettings.isVietnamese(this);
        LinearLayout screen = AppUi.screen(this, vi ? "Quản lý câu hỏi (Admin)" : "Question Management (Admin)", true);

        // Navigation buttons for Members B & C
        LinearLayout navPlaceholders = new LinearLayout(this);
        navPlaceholders.setOrientation(LinearLayout.HORIZONTAL);

        Button mockConfigBtn = AppUi.button(this, vi ? "Cấu hình thi thử" : "Mock Exam Config", false);
        mockConfigBtn.setTextSize(13);
        mockConfigBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminExamConfigActivity.class);
            startActivity(intent);
        });

        Button statsDashBtn = AppUi.button(this, vi ? "Dashboard thống kê" : "Stats Dashboard", false);
        statsDashBtn.setTextSize(13);
        statsDashBtn.setOnClickListener(v -> Toast.makeText(this, vi ? "Dashboard thống kê: Đang phát triển" : "Stats Dashboard: Under development", Toast.LENGTH_SHORT).show());

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp1.rightMargin = AppUi.dp(this, 6);
        navPlaceholders.addView(mockConfigBtn, lp1);

        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp2.leftMargin = AppUi.dp(this, 6);
        navPlaceholders.addView(statsDashBtn, lp2);
        AppUi.add(screen, navPlaceholders, 0);

        // Action Toolbar (Add, Import, Export)
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        Button addBtn = AppUi.button(this, vi ? "+ Thêm câu" : "+ Add", true);
        addBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, QuestionFormActivity.class);
            startActivity(intent);
        });
        Button importBtn = AppUi.button(this, vi ? "Import JSON" : "Import", false);
        importBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_JSON);
        });
        Button exportBtn = AppUi.button(this, vi ? "Export JSON" : "Export", false);
        exportBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "questions_backup.json");
            startActivityForResult(intent, REQ_EXPORT_JSON);
        });

        LinearLayout.LayoutParams ab1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        ab1.rightMargin = AppUi.dp(this, 4);
        LinearLayout.LayoutParams ab2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        ab2.rightMargin = AppUi.dp(this, 4);
        ab2.leftMargin = AppUi.dp(this, 4);
        LinearLayout.LayoutParams ab3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        ab3.leftMargin = AppUi.dp(this, 4);

        actionRow.addView(addBtn, ab1);
        actionRow.addView(importBtn, ab2);
        actionRow.addView(exportBtn, ab3);
        AppUi.add(screen, actionRow, 16);

        // Search & Filter
        searchInput = new EditText(this);
        searchInput.setHint(vi ? "Tìm kiếm theo ID hoặc từ khóa..." : "Search by ID or keyword...");
        searchInput.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12));
        searchInput.setBackground(AppUi.background(this, AppUi.SURFACE, 12));
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refreshQuestionList(); }
            @Override public void afterTextChanged(Editable s) {}
        });
        AppUi.add(screen, searchInput, 12);

        // Grade filter buttons row (All, 1..12)
        HorizontalScrollView gradeScroll = new HorizontalScrollView(this);
        gradeScroll.setHorizontalScrollBarEnabled(false);
        gradeFilterRow = new LinearLayout(this);
        gradeFilterRow.setOrientation(LinearLayout.HORIZONTAL);
        renderGradeFilterButtons();
        gradeScroll.addView(gradeFilterRow);
        AppUi.add(screen, gradeScroll, 12);

        // Question List Container
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(screen, listContainer, 16);

        refreshQuestionList();
    }

    private void renderGradeFilterButtons() {
        if (gradeFilterRow == null) return;
        gradeFilterRow.removeAllViews();
        boolean vi = LanguageSettings.isVietnamese(this);

        Button allBtn = AppUi.button(this, vi ? "Tất cả" : "All", currentGradeFilter == 0);
        allBtn.setMinHeight(AppUi.dp(this, 36));
        allBtn.setMinimumHeight(AppUi.dp(this, 36));
        allBtn.setOnClickListener(v -> {
            currentGradeFilter = 0;
            renderGradeFilterButtons();
            refreshQuestionList();
        });
        gradeFilterRow.addView(allBtn);

        for (int i = 1; i <= 12; i++) {
            final int gradeVal = i;
            Button gBtn = AppUi.button(this, "L" + gradeVal, currentGradeFilter == gradeVal);
            gBtn.setMinHeight(AppUi.dp(this, 36));
            gBtn.setMinimumHeight(AppUi.dp(this, 36));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            gp.leftMargin = AppUi.dp(this, 4);
            gBtn.setLayoutParams(gp);
            gBtn.setOnClickListener(v -> {
                currentGradeFilter = gradeVal;
                renderGradeFilterButtons();
                refreshQuestionList();
            });
            gradeFilterRow.addView(gBtn);
        }
    }

    private void refreshQuestionList() {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        boolean vi = LanguageSettings.isVietnamese(this);
        String query = searchInput != null ? searchInput.getText().toString() : "";
        List<Question> questions = repository.searchQuestions(query, currentGradeFilter);

        if (questions.isEmpty()) {
            AppUi.add(listContainer, AppUi.text(this, vi ? "Không tìm thấy câu hỏi nào." : "No questions found.", 15, AppUi.MUTED, false), 12);
            return;
        }

        for (Question q : questions) {
            LinearLayout card = AppUi.card(this);
            AppUi.add(card, AppUi.text(this, "ID: " + q.id + " | " + (vi ? "Lớp " : "Grade ") + q.grade + " | " + q.subject, 13, AppUi.BLUE, true), 0);
            AppUi.add(card, AppUi.text(this, vi ? q.questionVi : q.questionEn, 16, AppUi.TEXT, true), 8);

            String statusStr = q.isHidden ? (vi ? "Trạng thái: Đã ẩn" : "Status: Hidden") : (vi ? "Trạng thái: Đang hiện" : "Status: Visible");
            int statusColor = q.isHidden ? Color.rgb(164, 78, 37) : AppUi.GREEN;
            AppUi.add(card, AppUi.text(this, statusStr, 13, statusColor, false), 6);

            // Item actions row (Edit, Hide/Unhide, Delete)
            LinearLayout actionsRow = new LinearLayout(this);
            actionsRow.setOrientation(LinearLayout.HORIZONTAL);

            Button editBtn = AppUi.button(this, vi ? "Sửa" : "Edit", false);
            editBtn.setMinHeight(AppUi.dp(this, 40));
            editBtn.setMinimumHeight(AppUi.dp(this, 40));
            editBtn.setOnClickListener(v -> {
                Intent intent = new Intent(this, QuestionFormActivity.class);
                intent.putExtra("questionId", q.id);
                startActivity(intent);
            });

            Button hideBtn = AppUi.button(this, q.isHidden ? (vi ? "Hiện" : "Unhide") : (vi ? "Ẩn" : "Hide"), false);
            hideBtn.setMinHeight(AppUi.dp(this, 40));
            hideBtn.setMinimumHeight(AppUi.dp(this, 40));
            hideBtn.setOnClickListener(v -> {
                repository.setQuestionHidden(q.id, !q.isHidden);
                refreshQuestionList();
            });

            Button deleteBtn = AppUi.button(this, vi ? "Xóa" : "Delete", false);
            deleteBtn.setMinHeight(AppUi.dp(this, 40));
            deleteBtn.setMinimumHeight(AppUi.dp(this, 40));
            deleteBtn.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle(vi ? "Xác nhận xóa" : "Confirm Delete")
                        .setMessage(vi ? "Bạn có chắc muốn xóa câu hỏi ID " + q.id + "?" : "Are you sure to delete question ID " + q.id + "?")
                        .setPositiveButton(vi ? "Xóa" : "Delete", (dialog, which) -> {
                            repository.deleteQuestion(q.id);
                            refreshQuestionList();
                            Toast.makeText(this, vi ? "Đã xóa" : "Deleted", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                        .show();
            });

            LinearLayout.LayoutParams ap1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            ap1.rightMargin = AppUi.dp(this, 4);
            LinearLayout.LayoutParams ap2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            ap2.rightMargin = AppUi.dp(this, 4);
            ap2.leftMargin = AppUi.dp(this, 4);
            LinearLayout.LayoutParams ap3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            ap3.leftMargin = AppUi.dp(this, 4);

            actionsRow.addView(editBtn, ap1);
            actionsRow.addView(hideBtn, ap2);
            actionsRow.addView(deleteBtn, ap3);

            AppUi.add(card, actionsRow, 12);
            AppUi.add(listContainer, card, 10);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listContainer != null) {
            refreshQuestionList();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (requestCode == REQ_IMPORT_JSON) {
                importJsonFromUri(uri);
            } else if (requestCode == REQ_EXPORT_JSON) {
                exportJsonToUri(uri);
            }
        }
    }

    private void importJsonFromUri(Uri uri) {
        boolean vi = LanguageSettings.isVietnamese(this);
        try (InputStream is = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            JsonQuestionValidator.ValidationResult result = repository.importQuestionsFromJson(sb.toString());
            if (result.isValid) {
                Toast.makeText(this, vi ? "Import JSON thành công!" : "JSON imported successfully!", Toast.LENGTH_LONG).show();
                refreshQuestionList();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(vi ? "Lỗi Validate JSON" : "JSON Validation Error")
                        .setMessage(String.join("\n", result.errors))
                        .setPositiveButton("OK", null)
                        .show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void exportJsonToUri(Uri uri) {
        boolean vi = LanguageSettings.isVietnamese(this);
        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
            if (os != null) {
                String jsonStr = repository.exportQuestionsToJson();
                os.write(jsonStr.getBytes(StandardCharsets.UTF_8));
                Toast.makeText(this, vi ? "Export JSON thành công!" : "JSON exported successfully!", Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}