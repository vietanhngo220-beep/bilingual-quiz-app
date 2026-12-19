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
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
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
import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends Activity {
    private static final String PREF_NAME = "admin_prefs";
    private static final String PIN_KEY = "admin_pin";
    private static final String DEFAULT_PIN = "1234";

    private static final int REQ_IMPORT_JSON = 1001;
    private static final int REQ_EXPORT_JSON = 1002;

    private QuestionRepository repository;
    private LinearLayout listContainer;
    private EditText searchInput;
    private final int currentGradeFilter = 0; // 0 = All

    // RAM Cache of questions
    private List<Question> cachedQuestions = new ArrayList<>();

    // Expandable state for Grades 1 to 12
    private final boolean[] isExpanded = new boolean[13];
    private String lastQuery = "";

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
        LinearLayout screenRoot = AppUi.screen(this, vi ? "Quản lý câu hỏi (Admin)" : "Question Management (Admin)", true);

        // Header toolbar with VI / EN language toggle button
        LinearLayout headerBar = new LinearLayout(this);
        headerBar.setOrientation(LinearLayout.HORIZONTAL);
        headerBar.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);

        Button langToggle = AppUi.button(this, vi ? "EN" : "VI", false);
        langToggle.setTextSize(14);
        langToggle.setMinHeight(AppUi.dp(this, 40));
        langToggle.setMinimumHeight(AppUi.dp(this, 40));
        langToggle.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 4), AppUi.dp(this, 12), AppUi.dp(this, 4));
        langToggle.setOnClickListener(v -> {
            boolean currentVi = LanguageSettings.isVietnamese(this);
            LanguageSettings.setVietnamese(this, !currentVi);
            setupAdminUi();
        });
        headerBar.addView(langToggle);
        AppUi.add(screenRoot, headerBar, 0);

        // Navigation buttons for Members B & C
        LinearLayout navPlaceholders = new LinearLayout(this);
        navPlaceholders.setOrientation(LinearLayout.HORIZONTAL);
        Button mockConfigBtn = AppUi.button(this, vi ? "Cấu hình thi thử" : "Mock Exam Config", false);
        mockConfigBtn.setTextSize(13);
        mockConfigBtn.setOnClickListener(v -> Toast.makeText(this, vi ? "Cấu hình thi thử: Đang phát triển" : "Mock Exam Config: Under development", Toast.LENGTH_SHORT).show());

        Button statsDashBtn = AppUi.button(this, vi ? "Dashboard thống kê" : "Stats Dashboard", false);
        statsDashBtn.setTextSize(13);
        statsDashBtn.setOnClickListener(v -> startActivity(new Intent(this, StatisticsActivity.class)));

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp1.rightMargin = AppUi.dp(this, 6);
        navPlaceholders.addView(mockConfigBtn, lp1);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        lp2.leftMargin = AppUi.dp(this, 6);
        navPlaceholders.addView(statsDashBtn, lp2);
        AppUi.add(screenRoot, navPlaceholders, 4);

        // Action Toolbar (Add, Import, Export)
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        Button addBtn = AppUi.button(this, vi ? "+ Thêm câu" : "+ Add", true);
        addBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, QuestionFormActivity.class);
            startActivity(intent);
        });
        Button importBtn = AppUi.button(this, vi ? "Nhập JSON" : "Import JSON", false);
        importBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            startActivityForResult(intent, REQ_IMPORT_JSON);
        });
        Button exportBtn = AppUi.button(this, vi ? "Xuất JSON" : "Export JSON", false);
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
        AppUi.add(screenRoot, actionRow, 16);

        // Search bar
        searchInput = new EditText(this);
        searchInput.setHint(vi ? "Tìm kiếm theo ID hoặc từ khóa..." : "Search by ID or keyword...");
        searchInput.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12));
        searchInput.setBackground(AppUi.background(this, AppUi.SURFACE, 12));
        if (!lastQuery.isEmpty()) {
            searchInput.setText(lastQuery);
            searchInput.setSelection(lastQuery.length());
        }
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                lastQuery = s.toString();
                refreshQuestionList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        AppUi.add(screenRoot, searchInput, 12);

        // Question List Container grouped by Grade 1 - 12
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(screenRoot, listContainer, 16);

        reloadQuestionsAndRefresh();
    }

    private void reloadQuestionsAndRefresh() {
        cachedQuestions = repository.getAllQuestions(0);
        refreshQuestionList();
    }

    private void refreshQuestionList() {
        if (listContainer == null) return;
        listContainer.removeAllViews();
        boolean vi = LanguageSettings.isVietnamese(this);
        String query = searchInput != null ? searchInput.getText().toString().trim().toLowerCase() : "";

        // Group cached questions by grade 1..12 in memory
        List<List<Question>> gradeMap = new ArrayList<>();
        for (int g = 0; g <= 12; g++) {
            gradeMap.add(new ArrayList<>());
        }

        for (Question q : cachedQuestions) {
            if (q == null) continue;
            if (currentGradeFilter > 0 && q.grade != currentGradeFilter) continue;

            boolean matches = query.isEmpty()
                    || String.valueOf(q.id).toLowerCase().contains(query)
                    || (q.subject != null && q.subject.toLowerCase().contains(query))
                    || (q.questionVi != null && q.questionVi.toLowerCase().contains(query))
                    || (q.questionEn != null && q.questionEn.toLowerCase().contains(query));

            if (matches && q.grade >= 1 && q.grade <= 12) {
                gradeMap.get(q.grade).add(q);
            }
        }

        // Auto-expand logic when searching
        if (!query.isEmpty()) {
            for (int g = 1; g <= 12; g++) {
                isExpanded[g] = !gradeMap.get(g).isEmpty();
            }
        } else if (!lastQuery.isEmpty()) {
            // When query is cleared, reset all grades to collapsed
            for (int g = 1; g <= 12; g++) {
                isExpanded[g] = false;
            }
        }

        int totalFound = 0;
        for (int g = 1; g <= 12; g++) {
            if (currentGradeFilter > 0 && currentGradeFilter != g) {
                continue;
            }
            List<Question> gradeQuestions = gradeMap.get(g);
            if (gradeQuestions.isEmpty() && !query.isEmpty()) {
                continue; // skip empty grades during search
            }
            totalFound += gradeQuestions.size();

            // Grade Header Card
            LinearLayout gradeHeader = AppUi.card(this);
            gradeHeader.setBackground(AppUi.background(this, AppUi.LIGHT_BLUE, 14));
            gradeHeader.setFocusable(true);
            gradeHeader.setClickable(true);

            LinearLayout headerRow = new LinearLayout(this);
            headerRow.setOrientation(LinearLayout.HORIZONTAL);
            headerRow.setGravity(Gravity.CENTER_VERTICAL);
            headerRow.setFocusable(false);
            headerRow.setClickable(false);

            String gradeTitleText = (vi ? "Lớp " : "Grade ") + g + " · " + gradeQuestions.size() + (vi ? " câu" : (gradeQuestions.size() == 1 ? " question" : " questions"));
            TextView gradeTitle = AppUi.text(this, gradeTitleText, 16, AppUi.BLUE, true);
            gradeTitle.setFocusable(false);
            gradeTitle.setClickable(false);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            headerRow.addView(gradeTitle, tp);

            boolean isExp = isExpanded[g];
            TextView arrow = AppUi.text(this, isExp ? "▲" : "▼", 14, AppUi.BLUE, true);
            arrow.setFocusable(false);
            arrow.setClickable(false);
            headerRow.addView(arrow);

            gradeHeader.addView(headerRow);
            final int gradeIdx = g;
            gradeHeader.setOnClickListener(v -> {
                isExpanded[gradeIdx] = !isExpanded[gradeIdx];
                refreshQuestionList();
            });

            AppUi.add(listContainer, gradeHeader, 8);

            // If expanded, render question items inside direct container
            if (isExp) {
                LinearLayout gradeQuestionsContainer = new LinearLayout(this);
                gradeQuestionsContainer.setOrientation(LinearLayout.VERTICAL);

                if (gradeQuestions.isEmpty()) {
                    LinearLayout emptyCard = AppUi.card(this);
                    AppUi.add(emptyCard, AppUi.text(this, vi ? "Chưa có câu hỏi nào trong lớp này." : "No questions in this grade.", 14, AppUi.MUTED, false), 0);
                    gradeQuestionsContainer.addView(emptyCard);
                } else {
                    for (Question q : gradeQuestions) {
                        LinearLayout qCard = AppUi.card(this);
                        LinearLayout qHeaderRow = new LinearLayout(this);
                        qHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
                        qHeaderRow.setGravity(Gravity.CENTER_VERTICAL);

                        String qSubjectStr = q.subject != null ? q.subject : "";
                        String diffStr = getDifficultyLabel(q.difficulty, vi);
                        TextView qInfo = AppUi.text(this, "ID: " + q.id + " | " + qSubjectStr + " | [" + diffStr + "]", 13, AppUi.BLUE, true);
                        LinearLayout.LayoutParams qip = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                        qHeaderRow.addView(qInfo, qip);

                        // Popup Menu button '⋮'
                        TextView menuBtn = AppUi.text(this, "  ⋮  ", 18, AppUi.TEXT, true);
                        menuBtn.setPadding(AppUi.dp(this, 8), AppUi.dp(this, 4), AppUi.dp(this, 8), AppUi.dp(this, 4));
                        menuBtn.setOnClickListener(anchor -> {
                            PopupMenu popup = new PopupMenu(this, anchor);
                            popup.getMenu().add(0, 1, 0, vi ? "Sửa" : "Edit");
                            popup.getMenu().add(0, 2, 1, q.isHidden ? (vi ? "Hiện" : "Unhide") : (vi ? "Ẩn" : "Hide"));
                            popup.getMenu().add(0, 3, 2, vi ? "Xóa" : "Delete");
                            popup.setOnMenuItemClickListener(item -> {
                                int id = item.getItemId();
                                if (id == 1) {
                                    Intent intent = new Intent(this, QuestionFormActivity.class);
                                    intent.putExtra("questionId", q.id);
                                    startActivity(intent);
                                    return true;
                                } else if (id == 2) {
                                    repository.setQuestionHidden(q.id, !q.isHidden);
                                    reloadQuestionsAndRefresh();
                                    return true;
                                } else if (id == 3) {
                                    new AlertDialog.Builder(this)
                                            .setTitle(vi ? "Xác nhận xóa" : "Confirm Delete")
                                            .setMessage(vi ? "Bạn có chắc muốn xóa câu hỏi ID " + q.id + "?" : "Are you sure to delete question ID " + q.id + "?")
                                            .setPositiveButton(vi ? "Xóa" : "Delete", (dlg, w) -> {
                                                repository.deleteQuestion(q.id);
                                                reloadQuestionsAndRefresh();
                                                Toast.makeText(this, vi ? "Đã xóa" : "Deleted", Toast.LENGTH_SHORT).show();
                                            })
                                            .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                                            .show();
                                    return true;
                                }
                                return false;
                            });
                            popup.show();
                        });
                        qHeaderRow.addView(menuBtn);

                        AppUi.add(qCard, qHeaderRow, 0);

                        String qText = vi ? (q.questionVi != null ? q.questionVi : q.questionEn)
                                         : (q.questionEn != null ? q.questionEn : q.questionVi);
                        if (qText == null) qText = "";

                        AppUi.add(qCard, AppUi.text(this, qText, 15, AppUi.TEXT, true), 8);

                        String statusStr = q.isHidden ? (vi ? "Trạng thái: Đã ẩn" : "Status: Hidden") : (vi ? "Trạng thái: Đang hiện" : "Status: Visible");
                        int statusColor = q.isHidden ? Color.rgb(164, 78, 37) : AppUi.GREEN;
                        AppUi.add(qCard, AppUi.text(this, statusStr, 12, statusColor, false), 6);

                        LinearLayout.LayoutParams qParams = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        qParams.topMargin = AppUi.dp(this, 6);
                        gradeQuestionsContainer.addView(qCard, qParams);
                    }
                }
                AppUi.add(listContainer, gradeQuestionsContainer, 4);
            }
        }

        if (totalFound == 0) {
            LinearLayout noRes = AppUi.card(this);
            AppUi.add(noRes, AppUi.text(this, vi ? "Không tìm thấy câu hỏi nào phù hợp." : "No matching questions found.", 15, AppUi.MUTED, false), 0);
            AppUi.add(listContainer, noRes, 12);
        }
    }

    private String getDifficultyLabel(String diff, boolean vi) {
        String norm = Question.normalizeDifficulty(diff);
        if ("easy".equals(norm)) return vi ? "Dễ" : "Easy";
        if ("hard".equals(norm)) return vi ? "Khó" : "Hard";
        return vi ? "Trung bình" : "Medium";
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listContainer != null) {
            reloadQuestionsAndRefresh();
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
                reloadQuestionsAndRefresh();
            } else {
                new AlertDialog.Builder(this)
                        .setTitle(vi ? "Lỗi kiểm tra JSON" : "JSON Validation Error")
                        .setMessage(String.join("\n", result.errors))
                        .setPositiveButton(vi ? "Đóng" : "OK", null)
                        .show();
            }
        } catch (Exception e) {
            Toast.makeText(this, (vi ? "Lỗi nhập JSON: " : "Error: ") + e.getMessage(), Toast.LENGTH_LONG).show();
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
            Toast.makeText(this, (vi ? "Lỗi xuất JSON: " : "Error: ") + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
