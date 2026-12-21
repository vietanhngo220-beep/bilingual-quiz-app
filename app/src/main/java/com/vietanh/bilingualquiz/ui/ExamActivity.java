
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
import com.vietanh.bilingualquiz.data.ActiveExamSession;
import com.vietanh.bilingualquiz.data.ExamEngine;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.model.TestConfig;

import java.util.List;
import java.util.Locale;

public class ExamActivity extends Activity {
    private static final int WARNING_COLOR = AppUi.ERROR;
    private static final int FLAG_COLOR = Color.rgb(255, 193, 92);

    private boolean vi;
    private ActiveExamSession session;
    private CountDownTimer uiTimer;

    private TextView timerText;
    private TextView progressText;
    private TextView questionPrompt;
    private RadioGroup choicesGroup;
    private Button flagButton;
    private Button markedList;
    private AlertDialog activeDialog;
    private Button prevButton;
    private Button nextButton;
    private LinearLayout paletteRow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vi = LanguageSettings.isVietnamese(this);

        session = ActiveExamSession.restore(this);
        if (session == null) {
            TestConfig config = (TestConfig) getIntent().getSerializableExtra("config");
            if (config == null || savedInstanceState != null) {
                finish();
                return;
            }
            List<Question> pool = new QuestionRepository(this)
                    .getQuestionsByGradeAndDifficulty(config.grade, config.difficulty);
            List<Question> generated = ExamEngine.generateExam(pool, config.questionCount);
            if (generated.isEmpty()) {
                Toast.makeText(this, vi ? "Không có câu hỏi phù hợp để tạo đề."
                        : "No matching questions available.", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            session = ActiveExamSession.getOrCreate(this, config, generated);
        }

        if (session.isSubmitted) {
            openResultScreen();
            return;
        }

        buildLayout();
        renderQuestion();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session == null) return;
        if (session.isSubmitted) {
            openResultScreen();
            return;
        }
        long remaining = session.remainingMillis();
        if (remaining <= 0) {
            session.submit(this, true);
            openResultScreen();
        } else {
            startUiTimer(remaining);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (uiTimer != null) {
            uiTimer.cancel();
            uiTimer = null;
        }
    }

    @Override
    public void onBackPressed() {
        activeDialog = new AlertDialog.Builder(this)
                .setTitle(vi ? "Thoát bài thi?" : "Exit exam?")
                .setMessage(vi ? "Bài làm hiện tại sẽ không được lưu nếu bạn thoát."
                        : "Your current progress will be lost if you exit.")
                .setPositiveButton(vi ? "Thoát" : "Exit", (d, w) -> {
                    if (uiTimer != null) uiTimer.cancel();
                    ActiveExamSession.clear();
                    finish();
                })
                .setNegativeButton(vi ? "Ở lại" : "Stay", null)
                .show();
    }

    private void buildLayout() {
        LinearLayout screen = AppUi.screen(this,
                (vi ? "Thi thử lớp " : "Mock Exam Grade ") + session.config.grade, false);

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

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        paletteRow = new LinearLayout(this);
        paletteRow.setOrientation(LinearLayout.HORIZONTAL);
        scroll.addView(paletteRow);
        AppUi.add(headerCard, scroll, 12);
        AppUi.add(screen, headerCard, 12);

        LinearLayout qCard = AppUi.card(this);
        questionPrompt = AppUi.text(this, "", 19, AppUi.TEXT, true);
        AppUi.add(qCard, questionPrompt, 0);

        flagButton = AppUi.button(this, "", false);
        flagButton.setTextSize(13);
        flagButton.setMinHeight(AppUi.dp(this, 40));
        flagButton.setMinimumHeight(AppUi.dp(this, 40));
        flagButton.setOnClickListener(v -> {
            session.flagged[session.currentIndex] = !session.flagged[session.currentIndex];
            session.saveDraft();
            updateFlagButton();
            refreshPalette();
        });
        LinearLayout flags = new LinearLayout(this);
        markedList = AppUi.button(this, "", false);
        markedList.setTextSize(13);
        markedList.setOnClickListener(v -> showMarkedQuestions());
        flags.addView(flagButton, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(0, -2, 1);
        listParams.leftMargin = AppUi.dp(this, 8);
        flags.addView(markedList, listParams);
        AppUi.add(qCard, flags, 12);
        AppUi.add(screen, qCard, 16);

        choicesGroup = new RadioGroup(this);
        AppUi.add(screen, choicesGroup, 10);

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        prevButton = AppUi.button(this, vi ? "Câu trước" : "Previous", false);
        nextButton = AppUi.button(this, vi ? "Câu sau" : "Next", false);
        prevButton.setOnClickListener(v -> {
            if (session.currentIndex > 0) {
                session.currentIndex--;
                renderQuestion();
            }
        });
        nextButton.setOnClickListener(v -> {
            if (session.currentIndex < session.questions.size() - 1) {
                session.currentIndex++;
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

        Button submitBtn = AppUi.button(this, vi ? "Nộp bài" : "Submit Exam", true);
        submitBtn.setOnClickListener(v -> confirmSubmit());
        AppUi.add(screen, submitBtn, 12);
    }

    private void updateProgress() {
        int done = 0;
        for (int answer : session.selectedAnswers) if (answer >= 0) done++;
        progressText.setText(String.format(Locale.ROOT,
                vi ? "Câu %d/%d  •  Đã làm: %d" : "Q %d/%d  •  Done: %d",
                session.currentIndex + 1, session.questions.size(), done));
    }

    private void renderQuestion() {
        session.saveDraft();
        int idx = session.currentIndex;
        Question q = session.questions.get(idx);
        updateProgress();
        questionPrompt.setText(vi ? q.questionVi : q.questionEn);

        choicesGroup.setOnCheckedChangeListener(null);
        choicesGroup.removeAllViews();

        int[][] states = new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}};
        ColorStateList tint = new ColorStateList(states, new int[]{AppUi.BLUE, AppUi.MUTED});

        for (int i = 0; i < Question.OPTION_COUNT; i++) {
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

            if (session.selectedAnswers[idx] == optionIdx) {
                rb.setChecked(true);
            }
            rb.setOnClickListener(v -> {
                if (session.isSubmitted || session.remainingMillis() == 0) {
                    session.submit(this, true);
                    openResultScreen();
                    return;
                }
                session.selectedAnswers[idx] = optionIdx;
                session.saveDraft();
                refreshPalette();
                updateProgress();
            });
        }

        prevButton.setEnabled(idx > 0);
        prevButton.setAlpha(idx > 0 ? 1f : 0.45f);
        nextButton.setEnabled(idx < session.questions.size() - 1);
        nextButton.setAlpha(idx < session.questions.size() - 1 ? 1f : 0.45f);

        updateFlagButton();
        refreshPalette();
    }

    private void showMarkedQuestions() {
        java.util.List<Integer> indices = new java.util.ArrayList<>();
        java.util.List<String> labels = new java.util.ArrayList<>();
        for (int i = 0; i < session.flagged.length; i++) {
            if (!session.flagged[i]) continue;
            indices.add(i);
            String status = session.selectedAnswers[i] < 0
                    ? (vi ? "Chưa trả lời" : "Unanswered") : (vi ? "Đã trả lời" : "Answered");
            labels.add((vi ? "Câu " : "Question ") + (i + 1) + " · " + status);
        }
        activeDialog = new AlertDialog.Builder(this)
                .setTitle(vi ? "Câu đã đánh dấu" : "Marked questions")
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    session.currentIndex = indices.get(which);
                    renderQuestion();
                })
                .setNegativeButton(vi ? "Đóng" : "Close", null).show();
    }

    private void updateFlagButton() {
        int count = 0;
        for (boolean flag : session.flagged) if (flag) count++;
        markedList.setText(String.format(Locale.ROOT, vi ? "Danh sách (%d)" : "Marked (%d)", count));
        markedList.setEnabled(count > 0);
        markedList.setAlpha(count > 0 ? 1f : 0.55f);
        if (session.flagged[session.currentIndex]) {
            flagButton.setText(vi ? "★ Bỏ đánh dấu" : "★ Unmark");
            flagButton.setTextColor(FLAG_COLOR);
        } else {
            flagButton.setText(vi ? "☆ Đánh dấu" : "☆ Mark");
            flagButton.setTextColor(AppUi.BLUE);
        }
    }

    private void refreshPalette() {
        paletteRow.removeAllViews();
        for (int i = 0; i < session.questions.size(); i++) {
            final int idx = i;
            Button dot = new Button(this);
            dot.setText(String.valueOf(i + 1));
            dot.setTextSize(13);
            String state = session.selectedAnswers[i] >= 0 ? (vi ? "đã trả lời" : "answered")
                    : (vi ? "chưa trả lời" : "unanswered");
            dot.setContentDescription((vi ? "Câu " : "Question ") + (i + 1) + ", " + state
                    + (session.flagged[i] ? (vi ? ", đã đánh dấu" : ", marked") : ""));
            dot.setAllCaps(false);
            dot.setPadding(0, 0, 0, 0);

            int bgColor;
            int txtColor;
            if (i == session.currentIndex) {
                bgColor = AppUi.BLUE;
                txtColor = AppUi.BACKGROUND;
            } else if (session.flagged[i]) {
                bgColor = FLAG_COLOR;
                txtColor = AppUi.BACKGROUND;
            } else if (session.selectedAnswers[i] >= 0) {
                bgColor = AppUi.GREEN;
                txtColor = AppUi.BACKGROUND;
            } else {
                bgColor = AppUi.LIGHT_BLUE;
                txtColor = AppUi.TEXT;
            }
            dot.setTextColor(txtColor);
            dot.setBackground(AppUi.background(this, bgColor, 10));
            dot.setOnClickListener(v -> {
                session.currentIndex = idx;
                renderQuestion();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    AppUi.dp(this, 48), AppUi.dp(this, 48));
            lp.rightMargin = AppUi.dp(this, 6);
            paletteRow.addView(dot, lp);
        }
    }

    private void displayTime(long seconds) {
        timerText.setText(String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60));
        timerText.setTextColor(seconds <= 60 ? WARNING_COLOR : AppUi.BLUE);
    }

    private void startUiTimer(long millis) {
        if (uiTimer != null) uiTimer.cancel();
        uiTimer = new CountDownTimer(millis, 500) {
            @Override
            public void onTick(long msLeft) {
                if (session.isSubmitted) {
                    cancel();
                    openResultScreen();
                    return;
                }
                displayTime((msLeft + 999) / 1000);
            }

            @Override
            public void onFinish() {
                displayTime(0);
                session.submit(ExamActivity.this, true);
                openResultScreen();
            }
        }.start();
    }

    private void confirmSubmit() {
        int unanswered = 0;
        for (int a : session.selectedAnswers) if (a < 0) unanswered++;
        String msg = unanswered > 0
                ? (vi ? ("Bạn còn " + unanswered + " câu chưa trả lời. Vẫn nộp bài?")
                   : ("You have " + unanswered + " unanswered questions. Submit anyway?"))
                : (vi ? "Xác nhận nộp bài thi?" : "Confirm submitting your exam?");

        activeDialog = new AlertDialog.Builder(this)
                .setTitle(vi ? "Nộp bài" : "Submit Exam")
                .setMessage(msg)
                .setPositiveButton(vi ? "Nộp bài" : "Submit", (d, w) -> {
                    session.submit(this, false);
                    openResultScreen();
                })
                .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                .show();
    }

    private void openResultScreen() {
        if (isFinishing()) return;
        if (activeDialog != null) activeDialog.dismiss();
        if (uiTimer != null) {
            uiTimer.cancel();
            uiTimer = null;
        }
        if (session == null || session.savedResult == null) {
            finish();
            return;
        }

        if (session.autoSubmitted) {
            Toast.makeText(this, vi ? "Hết giờ! Hệ thống đã tự động nộp bài."
                    : "Time is up! Your exam was submitted automatically.", Toast.LENGTH_LONG).show();
        }

        ExamEngine.ExamResult result = session.savedResult;
        int grade = session.config.grade;
        long attemptId = session.savedAttemptId;
        boolean auto = session.autoSubmitted;

        ActiveExamSession.clear();

        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra("attemptId", attemptId);
        intent.putExtra("grade", grade);
        intent.putExtra("total", result.total);
        intent.putExtra("correct", result.correctCount);
        intent.putExtra("wrong", result.wrongCount);
        intent.putExtra("unanswered", result.unansweredCount);
        intent.putExtra("percentage", result.percentage);
        intent.putExtra("score10", result.scoreOutOf10);
        intent.putExtra("autoSubmitted", auto);
        startActivity(intent);
        finish();
    }
}