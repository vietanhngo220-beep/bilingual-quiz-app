package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.TestConfig;

public class TestConfigActivity extends Activity {
    private boolean vi;
    private int selectedLevel = 0; // 0: Tiểu học (1-5), 1: THCS (6-9), 2: THPT (10-12)
    private int selectedGrade = 1;
    private int selectedCount = 5;
    private int selectedMinutes = 5;
    private String selectedDifficulty = "all";

    private int availableQuestions = 0;

    private static final int[][] LEVEL_GRADES = {
            {1, 2, 3, 4, 5},
            {6, 7, 8, 9},
            {10, 11, 12}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vi = LanguageSettings.isVietnamese(this);
        render();
    }

    private void render() {
        LinearLayout screen = AppUi.screen(this, vi ? "Cấu hình thi thử" : "Mock Exam Setup", true);
        AppUi.add(screen, AppUi.text(this,
                vi ? "Chọn cấp học, lớp, số câu hỏi và thời lượng làm bài."
                        : "Choose school level, grade, question count, and duration.",
                15, AppUi.MUTED, false), 6);

        // 1. Chọn cấp học & lớp (1-12)
        LinearLayout gradeCard = AppUi.card(this);
        AppUi.add(gradeCard, AppUi.text(this, vi ? "Cấp học & Lớp" : "Level & Grade",
                16, AppUi.TEXT, true), 0);

        String[] levelLabelsVi = {"Tiểu học", "THCS", "THPT"};
        String[] levelLabelsEn = {"Primary", "Lower Sec", "Upper Sec"};
        LinearLayout levelRow = horizontalRow();
        for (int i = 0; i < 3; i++) {
            final int lvl = i;
            Button btn = AppUi.button(this, vi ? levelLabelsVi[i] : levelLabelsEn[i],
                    selectedLevel == lvl);
            btn.setTextSize(13);
            btn.setOnClickListener(v -> {
                selectedLevel = lvl;
                selectedGrade = LEVEL_GRADES[lvl][0]; // mặc định chọn lớp đầu của cấp đó
                render();
            });
            addEqual(levelRow, btn);
        }
        AppUi.add(gradeCard, levelRow, 12);

        // Danh sách lớp thuộc cấp đã chọn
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

        availableQuestions = new QuestionRepository(this).getQuestionsForExam(selectedGrade).size();
        TextView availableInfo = AppUi.text(this,
                (vi ? "Đang chọn: Lớp " : "Selected: Grade ") + selectedGrade
                        + " • " + (vi ? "Số câu hiện có: " : "Available: ") + availableQuestions,
                13, AppUi.MUTED, false);
        AppUi.add(gradeCard, availableInfo, 10);
        AppUi.add(screen, gradeCard, 18);

        // 2. Số câu hỏi
        LinearLayout countCard = AppUi.card(this);
        AppUi.add(countCard, AppUi.text(this, vi ? "Số lượng câu hỏi" : "Question count",
                16, AppUi.TEXT, true), 0);
        LinearLayout countRow = horizontalRow();
        int[] counts = {5, 10, 20};
        for (int c : counts) {
            Button btn = AppUi.button(this, c + (vi ? " câu" : " Qs"), selectedCount == c);
            btn.setOnClickListener(v -> {
                selectedCount = c;
                render();
            });
            addEqual(countRow, btn);
        }
        AppUi.add(countCard, countRow, 12);
        AppUi.add(screen, countCard, 14);

        // 3. Thời lượng
        LinearLayout timeCard = AppUi.card(this);
        AppUi.add(timeCard, AppUi.text(this, vi ? "Thời gian làm bài" : "Time limit",
                16, AppUi.TEXT, true), 0);
        LinearLayout timeRow = horizontalRow();
        int[] times = {1, 5, 15};
        for (int m : times) {
            Button btn = AppUi.button(this, m + (vi ? " phút" : " min"), selectedMinutes == m);
            btn.setOnClickListener(v -> {
                selectedMinutes = m;
                render();
            });
            addEqual(timeRow, btn);
        }
        AppUi.add(timeCard, timeRow, 12);
        AppUi.add(screen, timeCard, 14);

        // 4. Mức độ
        LinearLayout diffCard = AppUi.card(this);
        AppUi.add(diffCard, AppUi.text(this, vi ? "Mức độ" : "Difficulty",
                16, AppUi.TEXT, true), 0);
        LinearLayout diffRow = horizontalRow();
        String[] diffs = {"all", "easy", "medium", "hard"};
        String[] labelsVi = {"Tất cả", "Dễ", "TB", "Khó"};
        String[] labelsEn = {"All", "Easy", "Med", "Hard"};
        for (int i = 0; i < diffs.length; i++) {
            String key = diffs[i];
            Button btn = AppUi.button(this, vi ? labelsVi[i] : labelsEn[i],
                    selectedDifficulty.equals(key));
            btn.setTextSize(13);
            btn.setOnClickListener(v -> {
                selectedDifficulty = key;
                render();
            });
            addEqual(diffRow, btn);
        }
        AppUi.add(diffCard, diffRow, 12);
        AppUi.add(screen, diffCard, 14);

        // Nút bắt đầu
        Button startBtn = AppUi.button(this, vi ? "Bắt đầu làm bài" : "Start Exam", true);
        startBtn.setOnClickListener(v -> startExam());
        AppUi.add(screen, startBtn, 22);
    }

    private void startExam() {
        if (availableQuestions == 0) {
            Toast.makeText(this, vi ? "Chưa có câu hỏi cho lớp này."
                    : "No questions available for this grade.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selectedCount > availableQuestions) {
            Toast.makeText(this,
                    vi ? ("Chỉ có tối đa " + availableQuestions + " câu cho lớp " + selectedGrade)
                            : ("Only " + availableQuestions + " questions available for grade " + selectedGrade),
                    Toast.LENGTH_LONG).show();
            return;
        }
        TestConfig config = new TestConfig(selectedGrade, selectedCount, selectedMinutes, selectedDifficulty);
        Intent intent = new Intent(this, ExamActivity.class);
        intent.putExtra("config", config);
        startActivity(intent);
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
