package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.ExamConfigStorage;
import com.vietanh.bilingualquiz.data.QuestionRepository;

public class AdminExamConfigActivity extends Activity {
    private boolean vi;
    private int selectedLevel = 0; // 0: Tiểu học (1-5), 1: THCS (6-9), 2: THPT (10-12)
    private int selectedGrade = 1;

    private QuestionRepository repository;
    private EditText countInput;
    private EditText minutesInput;
    private CheckBox publishCheckBox;

    private static final int[][] LEVEL_GRADES = {
            {1, 2, 3, 4, 5},
            {6, 7, 8, 9},
            {10, 11, 12}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminDashboardActivity.isUnlocked()) {
            finish();
            return;
        }
        vi = LanguageSettings.isVietnamese(this);
        repository = new QuestionRepository(this);
        render();
    }

    private void render() {
        LinearLayout screen = AppUi.screen(this,
                vi ? "Cấu hình bộ đề (Admin)" : "Exam Set Config (Admin)", true);

        AppUi.add(screen, AppUi.text(this,
                vi ? "Thiết lập số câu mặc định, thời lượng và trạng thái công khai cho từng lớp."
                        : "Configure default question count, duration, and visibility per grade.",
                14, AppUi.MUTED, false), 4);

        // 1. Chọn Cấp học & Lớp (1-12)
        LinearLayout gradeCard = AppUi.card(this);
        AppUi.add(gradeCard, AppUi.text(this, vi ? "Chọn lớp cấu hình" : "Select Grade",
                16, AppUi.TEXT, true), 0);

        String[] levelLabelsVi = {"Tiểu học", "THCS", "THPT"};
        String[] levelLabelsEn = {"Primary", "Lower Sec", "Upper Sec"};
        LinearLayout levelRow = horizontalRow();
        for (int i = 0; i < 3; i++) {
            final int lvl = i;
            Button btn = AppUi.button(this, vi ? levelLabelsVi[i] : levelLabelsEn[i], selectedLevel == lvl);
            btn.setTextSize(13);
            btn.setOnClickListener(v -> {
                selectedLevel = lvl;
                selectedGrade = LEVEL_GRADES[lvl][0];
                render();
            });
            addEqual(levelRow, btn);
        }
        AppUi.add(gradeCard, levelRow, 10);

        LinearLayout gradeRow = horizontalRow();
        for (int g : LEVEL_GRADES[selectedLevel]) {
            Button btn = AppUi.button(this, String.valueOf(g), selectedGrade == g);
            btn.setTextSize(14);
            btn.setOnClickListener(v -> {
                selectedGrade = g;
                render();
            });
            addEqual(gradeRow, btn);
        }
        AppUi.add(gradeCard, gradeRow, 10);

        int available = repository.getQuestionsByGrade(selectedGrade).size();
        TextView stockInfo = AppUi.text(this,
                (vi ? "Lớp " : "Grade ") + selectedGrade + " • "
                        + (vi ? "Số câu đang hiện trong kho: " : "Active questions in DB: ") + available,
                14, AppUi.BLUE, true);
        AppUi.add(gradeCard, stockInfo, 10);
        AppUi.add(screen, gradeCard, 14);

        // 2. Form thông số cấu hình
        ExamConfigStorage.GradeExamConfig currentCfg = ExamConfigStorage.getConfig(this, selectedGrade);

        LinearLayout formCard = AppUi.card(this);
        AppUi.add(formCard, AppUi.text(this,
                vi ? "Thông số đề thi Lớp " + selectedGrade : "Exam Parameters for Grade " + selectedGrade,
                16, AppUi.TEXT, true), 0);

        // Số câu mặc định
        AppUi.add(formCard, AppUi.text(this,
                vi ? "Số câu hỏi mặc định (tối đa " + available + " câu):"
                        : "Default question count (max " + available + "):",
                14, AppUi.MUTED, false), 12);
        countInput = createNumberInput(String.valueOf(currentCfg.defaultCount));
        AppUi.add(formCard, countInput, 6);

        // Thời lượng mặc định
        AppUi.add(formCard, AppUi.text(this,
                vi ? "Thời lượng làm bài mặc định (phút):" : "Default duration (minutes):",
                14, AppUi.MUTED, false), 12);
        minutesInput = createNumberInput(String.valueOf(currentCfg.defaultMinutes));
        AppUi.add(formCard, minutesInput, 6);

        // Trạng thái công khai
        publishCheckBox = new CheckBox(this);
        publishCheckBox.setText(vi ? "Công khai bộ đề này cho người học thi thử"
                : "Publish this exam set for users");
        publishCheckBox.setTextSize(15);
        publishCheckBox.setTextColor(AppUi.TEXT);
        publishCheckBox.setChecked(currentCfg.isPublished);
        AppUi.add(formCard, publishCheckBox, 14);

        AppUi.add(screen, formCard, 14);

        // Nút Lưu cấu hình
        Button saveBtn = AppUi.button(this, vi ? "Lưu cấu hình bộ đề" : "Save Exam Config", true);
        saveBtn.setOnClickListener(v -> handleSave(available));
        AppUi.add(screen, saveBtn, 18);
    }

    private void handleSave(int availableQuestions) {
        String countStr = countInput.getText().toString().trim();
        String minStr = minutesInput.getText().toString().trim();

        if (countStr.isEmpty() || minStr.isEmpty()) {
            Toast.makeText(this, vi ? "Vui lòng nhập đầy đủ số câu và thời gian!"
                    : "Please enter both question count and duration!", Toast.LENGTH_SHORT).show();
            return;
        }

        int count;
        int minutes;
        try {
            count = Integer.parseInt(countStr);
            minutes = Integer.parseInt(minStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, vi ? "Giá trị nhập phải là số nguyên!"
                    : "Values must be integers!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (count <= 0) {
            Toast.makeText(this, vi ? "Số câu hỏi phải lớn hơn 0!"
                    : "Question count must be greater than 0!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (count > availableQuestions) {
            Toast.makeText(this,
                    vi ? ("Không thể lưu: Lớp " + selectedGrade + " chỉ có " + availableQuestions + " câu đang hiện!")
                            : ("Cannot save: Grade " + selectedGrade + " only has " + availableQuestions + " active questions!"),
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (minutes <= 0 || minutes > 180) {
            Toast.makeText(this, vi ? "Thời lượng phải từ 1 đến 180 phút!"
                    : "Duration must be between 1 and 180 minutes!", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isPublished = publishCheckBox.isChecked();
        ExamConfigStorage.saveConfig(this, selectedGrade, count, minutes, isPublished);

        Toast.makeText(this,
                vi ? ("Đã lưu cấu hình thi thử cho Lớp " + selectedGrade)
                        : ("Saved exam config for Grade " + selectedGrade),
                Toast.LENGTH_SHORT).show();
    }

    private EditText createNumberInput(String initialValue) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(initialValue);
        input.setTextSize(16);
        input.setTextColor(AppUi.TEXT);
        int pad = AppUi.dp(this, 12);
        input.setPadding(pad, pad, pad, pad);
        android.graphics.drawable.GradientDrawable bg = AppUi.background(this, AppUi.LIGHT_BLUE, 10);
        bg.setStroke(AppUi.dp(this, 1), AppUi.BORDER);
        input.setBackground(bg);
        return input;
    }

    private LinearLayout horizontalRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private void addEqual(LinearLayout row, Button btn) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        int margin = AppUi.dp(this, 3);
        params.setMargins(margin, 0, margin, 0);
        row.addView(btn, params);
    }
}
