package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.ExamEngine;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.data.QuizDbHelper;
import com.vietanh.bilingualquiz.model.ExamAnswer;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.model.TestConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ExamActivity extends Activity {
    private static final int WARNING_COLOR = Color.rgb(198, 40, 40);
    private static final int FLAG_COLOR = Color.rgb(217, 119, 6);

    private boolean vi;
    private TestConfig config;
    private List<Question> questions;
    private int[] selectedAnswers;
    private boolean[] flagged;
    private int currentIndex = 0;

    private long endTimeMillis;
    private CountDownTimer timer;
    private boolean isSubmitted = false;

    private TextView timerText;
    private TextView progressText;
    private TextView questionPrompt;
    private RadioGroup choicesGroup;
    private Button flagButton;
    private Button prevButton;
    private Button nextButton;
    private LinearLayout paletteRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vi = LanguageSettings.isVietnamese(this);
        config = (TestConfig) getIntent().getSerializableExtra("config");
        if (config == null) {
            config = new TestConfig(8, 5, 5, "all");
        }

        List<Question> pool = new QuestionRepository(this).getQuestionsForExam(config.grade);
        questions = ExamEngine.generateExam(pool, config.questionCount);
        if (questions.isEmpty()) {
            Toast.makeText(this, vi ? "Không có câu hỏi để tạo đề." : "No questions available.",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        selectedAnswers = new int[questions.size()];
        Arrays.fill(selectedAnswers, -1);
        flagged = new boolean[questions.size()];
        endTimeMillis = System.currentTimeMillis() + config.durationMinutes * 60_000L;

        buildLayout();
        renderQuestion();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isSubmitted) return;
        long remaining = endTimeMillis - System.currentTimeMillis();
        if (remaining <= 0) {
            submitExam(true);
        } else {
            startTimer(remaining);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    @Override
    public void onBackPressed() {
        new AlertDialog.Builder(this)
                .setTitle(vi ? "Thoát bài thi?" : "Exit exam?")
                .setMessage(vi ? "Bài làm hiện tại sẽ không được lưu nếu bạn thoát."
                        : "Your current progress will be lost if you exit.")
                .setPositiveButton(vi ? "Thoát" : "Exit", (d, w) -> {
                    isSubmitted = true;
                    if (timer != null) timer.cancel();
                    finish();
                })
                .setNegativeButton(vi ? "Ở lại" : "Stay", null)
                .show();
    }

    private void buildLayout() {
        LinearLayout screen = AppUi.screen(this,
                (vi ? "Thi thử lớp " : "Mock Exam Grade ") + config.grade, false);

        // Thanh trạng thái: tiến độ + đồng hồ đếm ngược
        LinearLayout headerCard = AppUi.card(this);
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        progressText = AppUi.text(this, "", 15, AppUi.MUTED, true);
        timerText = AppUi.text(this, "00:00", 20, AppUi.BLUE, true);
        topRow.addView(progressText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        topRow.addView(timerText);
        AppUi.add(headerCard, topRow, 0);

        // Danh sách nút chọn nhanh từng câu
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        paletteRow = new LinearLayout(this);
        paletteRow.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(paletteRow);
        AppUi.add(headerCard, scroll, 12);
        AppUi.add(screen, headerCard, 12);

        // Thẻ câu hỏi
        LinearLayout qCard = AppUi.card(this);
        questionPrompt = AppUi.text(this, "", 19, AppUi.TEXT, true);
        AppUi.add(qCard, questionPrompt, 0);

        flagButton = AppUi.button(this, "", false);
        flagButton.setTextSize(13);
        flagButton.setMinHeight(AppUi.dp(this, 40));
        flagButton.setMinimumHeight(AppUi.dp(this, 40));
        flagButton.setOnClickListener(v -> {
            flagged[currentIndex] = !flagged[currentIndex];
            updateFlagButton();
            refreshPalette();
        });
        AppUi.add(qCard, flagButton, 12);
        AppUi.add(screen, qCard, 16);

        // Danh sách 4 đáp án
        choicesGroup = new RadioGroup(this);
        AppUi.add(screen, choicesGroup, 10);

        // Nút Câu trước / Câu sau
        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        prevButton = AppUi.button(this, vi ? "Câu trước" : "Previous", false);
        nextButton = AppUi.button(this, vi ? "Câu sau" : "Next", false);
        prevButton.setOnClickListener(v -> {
            if (currentIndex > 0) {
                currentIndex--;
                renderQuestion();
            }
        });
        nextButton.setOnClickListener(v -> {
            if (currentIndex < questions.size() - 1) {
                currentIndex++;
                renderQuestion();
            }
        });
        LinearLayout.LayoutParams leftP = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        leftP.rightMargin = AppUi.dp(this, 6);
        LinearLayout.LayoutParams rightP = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        rightP.leftMargin = AppUi.dp(this, 6);
        navRow.addView(prevButton, leftP);
        navRow.addView(nextButton, rightP);
        AppUi.add(screen, navRow, 18);

        // Nút Nộp bài
        Button submitBtn = AppUi.button(this, vi ? "Nộp bài" : "Submit Exam", true);
        submitBtn.setOnClickListener(v -> confirmSubmit());
        AppUi.add(screen, submitBtn, 12);
    }

    private void renderQuestion() {
        Question q = questions.get(currentIndex);
        int answeredCount = 0;
        for (int a : selectedAnswers) if (a >= 0) answeredCount++;

        progressText.setText((vi ? "Câu " : "Q ") + (currentIndex + 1) + "/" + questions.size()
                + "  •  " + (vi ? "Đã làm: " : "Done: ") + answeredCount);
        questionPrompt.setText(vi ? q.questionVi : q.questionEn);

        choicesGroup.setOnCheckedChangeListener(null);
        choicesGroup.removeAllViews();

        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        ColorStateList tint = new ColorStateList(states, new int[]{AppUi.BLUE, AppUi.MUTED});

        for (int i = 0; i < q.options.length; i++) {
            final int optionIdx = i;
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setText(q.getOption(i, vi));
            rb.setTextSize(16);
            rb.setTextColor(AppUi.TEXT);
            rb.setButtonTintList(tint);
            rb.setMinHeight(AppUi.dp(this, 54));
            rb.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12),
                    AppUi.dp(this, 12), AppUi.dp(this, 12));
            StateListDrawable bg = new StateListDrawable();
            bg.addState(new int[]{android.R.attr.state_checked},
                    AppUi.background(this, AppUi.LIGHT_BLUE, 14));
            bg.addState(new int[]{}, AppUi.background(this, AppUi.SURFACE, 14));
            rb.setBackground(bg);

            RadioGroup.LayoutParams lp = new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = AppUi.dp(this, 8);
            choicesGroup.addView(rb, lp);

            if (selectedAnswers[currentIndex] == optionIdx) {
                rb.setChecked(true);
            }
            rb.setOnClickListener(v -> {
                if (isSubmitted) return;
                selectedAnswers[currentIndex] = optionIdx;
                refreshPalette();
                int done = 0;
                for (int a : selectedAnswers) if (a >= 0) done++;
                progressText.setText((vi ? "Câu " : "Q ") + (currentIndex + 1) + "/" + questions.size()
                        + "  •  " + (vi ? "Đã làm: " : "Done: ") + done);
            });
        }

        prevButton.setEnabled(currentIndex > 0);
        prevButton.setAlpha(currentIndex > 0 ? 1f : 0.45f);
        nextButton.setEnabled(currentIndex < questions.size() - 1);
        nextButton.setAlpha(currentIndex < questions.size() - 1 ? 1f : 0.45f);

        updateFlagButton();
        refreshPalette();
    }

    private void updateFlagButton() {
        if (flagged[currentIndex]) {
            flagButton.setText(vi ? "★ Đã đánh dấu xem lại" : "★ Marked for review");
            flagButton.setTextColor(FLAG_COLOR);
        } else {
            flagButton.setText(vi ? "☆ Đánh dấu cần xem lại" : "☆ Mark for review");
            flagButton.setTextColor(AppUi.BLUE);
        }
    }

    private void refreshPalette() {
        paletteRow.removeAllViews();
        for (int i = 0; i < questions.size(); i++) {
            final int idx = i;
            Button dot = new Button(this);
            dot.setText(String.valueOf(i + 1));
            dot.setTextSize(13);
            dot.setAllCaps(false);
            dot.setPadding(0, 0, 0, 0);

            int bgColor;
            int txtColor;
            if (i == currentIndex) {
                bgColor = AppUi.BLUE;
                txtColor = Color.WHITE;
            } else if (flagged[i]) {
                bgColor = FLAG_COLOR;
                txtColor = Color.WHITE;
            } else if (selectedAnswers[i] >= 0) {
                bgColor = AppUi.GREEN;
                txtColor = Color.WHITE;
            } else {
                bgColor = AppUi.LIGHT_BLUE;
                txtColor = AppUi.TEXT;
            }
            dot.setTextColor(txtColor);
            dot.setBackground(AppUi.background(this, bgColor, 10));
            dot.setOnClickListener(v -> {
                currentIndex = idx;
                renderQuestion();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    AppUi.dp(this, 38), AppUi.dp(this, 38));
            lp.rightMargin = AppUi.dp(this, 6);
            paletteRow.addView(dot, lp);
        }
    }

    private void startTimer(long millis) {
        if (timer != null) timer.cancel();
        timer = new CountDownTimer(millis, 1000) {
            @Override
            public void onTick(long msLeft) {
                long totalSec = msLeft / 1000;
                long min = totalSec / 60;
                long sec = totalSec % 60;
                timerText.setText(String.format(Locale.US, "%02d:%02d", min, sec));
                // Cảnh báo đỏ khi còn dưới 60 giây
                timerText.setTextColor(totalSec <= 60 ? WARNING_COLOR : AppUi.BLUE);
            }

            @Override
            public void onFinish() {
                timerText.setText("00:00");
                submitExam(true);
            }
        }.start();
    }

    private void confirmSubmit() {
        int unanswered = 0;
        for (int a : selectedAnswers) if (a < 0) unanswered++;
        String msg = unanswered > 0
                ? (vi ? ("Bạn còn " + unanswered + " câu chưa trả lời. Vẫn nộp bài?")
                   : ("You have " + unanswered + " unanswered questions. Submit anyway?"))
                : (vi ? "Xác nhận nộp bài thi?" : "Confirm submitting your exam?");

        new AlertDialog.Builder(this)
                .setTitle(vi ? "Nộp bài" : "Submit Exam")
                .setMessage(msg)
                .setPositiveButton(vi ? "Nộp bài" : "Submit", (d, w) -> submitExam(false))
                .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                .show();
    }

    private void submitExam(boolean autoSubmitted) {
        if (isSubmitted) return;
        isSubmitted = true;
        if (timer != null) {
            timer.cancel();
            timer = null;
        }

        ExamEngine.ExamResult result = ExamEngine.gradeExam(questions, selectedAnswers, vi);

        long attemptId;
        try (QuizDbHelper db = new QuizDbHelper(this)) {
            attemptId = db.saveAttempt(config.grade, result.correctCount, result.total);
            for (ExamAnswer ans : result.answers) {
                db.saveExamAnswer(attemptId, ans);
                if (!ans.isCorrect) {
                    db.saveWrongQuestion(ans.questionId, config.grade,
                            ans.questionVi, ans.questionEn, ans.correctAnswer);
                }
            }
        }

        if (autoSubmitted) {
            Toast.makeText(this, vi ? "Hết giờ! Hệ thống đã tự động nộp bài."
                    : "Time is up! Your exam was submitted automatically.", Toast.LENGTH_LONG).show();
        }

        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra("attemptId", attemptId);
        intent.putExtra("grade", config.grade);
        intent.putExtra("total", result.total);
        intent.putExtra("correct", result.correctCount);
        intent.putExtra("wrong", result.wrongCount);
        intent.putExtra("unanswered", result.unansweredCount);
        intent.putExtra("percentage", result.percentage);
        intent.putExtra("score10", result.scoreOutOf10);
        intent.putExtra("autoSubmitted", autoSubmitted);
        startActivity(intent);
        finish();
    }
}
