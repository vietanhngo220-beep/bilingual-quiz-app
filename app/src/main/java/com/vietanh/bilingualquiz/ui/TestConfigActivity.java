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
import com.vietanh.bilingualquiz.data.ActiveExamSession;
import com.vietanh.bilingualquiz.data.ExamConfigStorage;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.TestConfig;

import java.util.LinkedHashSet;
import java.util.Set;

public class TestConfigActivity extends Activity {
    private boolean vi;
    private int selectedLevel = 0; // 0: Tiểu học (1-5), 1: THCS (6-9), 2: THPT (10-12)
    private int selectedGrade = 1;
    private int selectedCount = 5;
    private int selectedMinutes = 5;
    private String selectedDifficulty = "all";

    private int availableQuestions = 0;
    private ExamConfigStorage.GradeExamConfig adminConfig;

    private static final int[][] LEVEL_GRADES = {
            {1, 2, 3, 4, 5},
            {6, 7, 8, 9},
            {10, 11, 12}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vi = LanguageSettings.isVietnamese(this);
        applyAdminDefaults(selectedGrade);
    }

    @Override
    protected void onResume() {
        super.onResume();
        vi = LanguageSettings.isVietnamese(this);
        refreshAdminConfig();
        render();
    }

    private boolean refreshAdminConfig() {
        ExamConfigStorage.GradeExamConfig latest = ExamConfigStorage.getConfig(this, selectedGrade);
        if (latest.defaultCount == adminConfig.defaultCount
                && latest.defaultMinutes == adminConfig.defaultMinutes
                && latest.isPublished == adminConfig.isPublished) return false;
        applyAdminDefaults(selectedGrade);
        return true;
    }

    private void applyAdminDefaults(int grade) {
        adminConfig = ExamConfigStorage.getConfig(this, grade);
        selectedCount = adminConfig.defaultCount;
        selectedMinutes = adminConfig.defaultMinutes;
    }

    private void render() {
        adminConfig = ExamConfigStorage.getConfig(this, selectedGrade);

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
                selectedGrade = LEVEL_GRADES[lvl][0];
                applyAdminDefaults(selectedGrade);
                render();
            });
            addEqual(levelRow, btn);
        }
        AppUi.add(gradeCard, levelRow, 12);

        LinearLayout gradeRow = horizontalRow();
        for (int g : LEVEL_GRADES[selectedLevel]) {
            Button btn = AppUi.button(this, String.valueOf(g), selectedGrade == g);
            btn.setTextSize(14);
            btn.setOnClickListener(v -> {
                selectedGrade = g;
                applyAdminDefaults(selectedGrade);
                render();
            });
            addEqual(gradeRow, btn);
        }
        AppUi.add(gradeCard, gradeRow, 10);

        // Lọc số câu khả dụng theo CẢ lớp và độ khó đang chọn
        availableQuestions = new QuestionRepository(this)
                .getQuestionsByGradeAndDifficulty(selectedGrade, selectedDifficulty).size();

        TextView availableInfo = AppUi.text(this,
                (vi ? "Đang chọn: Lớp " : "Selected: Grade ") + selectedGrade
                        + " • " + (vi ? "Số câu khả dụng: " : "Available: ") + availableQuestions,
                13, availableQuestions > 0 ? AppUi.MUTED : AppUi.ERROR, false);
        AppUi.add(gradeCard, availableInfo, 10);

        // Hiển thị trạng thái công khai từ Admin
        if (!adminConfig.isPublished) {
            TextView lockedWarning = AppUi.text(this,
                    vi ? "⚠ Bộ đề lớp này hiện đang tạm khóa bởi Quản trị viên."
                            : "⚠ This grade's exam set is currently locked by Admin.",
                    13, AppUi.ERROR, true);
            AppUi.add(gradeCard, lockedWarning, 6);
        }

        AppUi.add(screen, gradeCard, 18);

        // 2. Số câu hỏi (gồm cả mức mặc định của Admin nếu khác 5, 10, 20)
        LinearLayout countCard = AppUi.card(this);
        AppUi.add(countCard, AppUi.text(this, vi ? "Số lượng câu hỏi" : "Question count",
                16, AppUi.TEXT, true), 0);
        LinearLayout countRow = horizontalRow();
        Set<Integer> countOptions = new LinkedHashSet<>();
        // Keep the preferred size when switching filters, but offer only valid lengths.
        if (availableQuestions > 0) {
            for (int option : new int[]{adminConfig.defaultCount, 5, 10, 20}) {
                countOptions.add(Math.min(option, availableQuestions));
            }
        } else {
            AppUi.add(countCard, AppUi.text(this, vi ? "Không có câu phù hợp" : "No matching questions",
                    14, AppUi.MUTED, false), 8);
        }
        for (int c : countOptions) {
            Button btn = AppUi.button(this, c + (vi ? " câu" : " Qs"), effectiveCount() == c);
            btn.setTextSize(13);
            btn.setOnClickListener(v -> {
                selectedCount = c;
                render();
            });
            addEqual(countRow, btn);
        }
        AppUi.add(countCard, countRow, 12);
        AppUi.add(screen, countCard, 14);

        // 3. Thời lượng (gồm cả thời lượng mặc định của Admin nếu khác 1, 5, 15)
        LinearLayout timeCard = AppUi.card(this);
        AppUi.add(timeCard, AppUi.text(this, vi ? "Thời gian làm bài" : "Time limit",
                16, AppUi.TEXT, true), 0);
        LinearLayout timeRow = horizontalRow();
        Set<Integer> timeOptions = new LinkedHashSet<>();
        timeOptions.add(adminConfig.defaultMinutes);
        timeOptions.add(1);
        timeOptions.add(5);
        timeOptions.add(15);
        for (int m : timeOptions) {
            Button btn = AppUi.button(this, m + (vi ? " phút" : " min"), selectedMinutes == m);
            btn.setTextSize(13);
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
        boolean canStart = adminConfig.isPublished && availableQuestions > 0;
        Button startBtn = AppUi.button(this, vi ? "Bắt đầu làm bài" : "Start Exam", canStart);
        startBtn.setEnabled(canStart);
        startBtn.setClickable(canStart);
        startBtn.setAlpha(canStart ? 1f : 0.5f);
        if (canStart) {
            startBtn.setOnClickListener(v -> startExam());
        }
        AppUi.add(screen, startBtn, 22);
    }

    private int effectiveCount() {
        return Math.min(selectedCount, availableQuestions);
    }

    private void startExam() {
        if (refreshAdminConfig()) {
            render();
            Toast.makeText(this, vi ? "Cấu hình đề vừa thay đổi. Vui lòng kiểm tra lại."
                    : "Exam settings changed. Please review them.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!adminConfig.isPublished) {
            Toast.makeText(this, vi ? "Bộ đề lớp này đang bị Admin khóa, không thể thi thử!"
                    : "This grade's exam set is locked by Admin!", Toast.LENGTH_LONG).show();
            return;
        }
        if (availableQuestions == 0) {
            Toast.makeText(this, vi ? "Chưa có câu hỏi phù hợp cho lớp và độ khó này."
                    : "No matching questions available for this grade and difficulty.", Toast.LENGTH_SHORT).show();
            return;
        }
        // Xóa phiên thi cũ (nếu có) trước khi bắt đầu bài thi mới
        ActiveExamSession.clear();

        TestConfig config = new TestConfig(selectedGrade, effectiveCount(), selectedMinutes, selectedDifficulty);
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
        btn.setPadding(margin, btn.getPaddingTop(), margin, btn.getPaddingBottom());
        params.setMargins(margin, 0, margin, 0);
        row.addView(btn, params);
    }
}