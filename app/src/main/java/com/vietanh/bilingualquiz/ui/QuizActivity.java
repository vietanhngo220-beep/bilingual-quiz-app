package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.data.QuizDbHelper;
import com.vietanh.bilingualquiz.model.Question;

import java.util.List;

public class QuizActivity extends Activity {
    private int gradeId;
    private List<Question> questions;
    private int currentIndex = 0;
    private int[] selectedIndices;
    private boolean[] answered;

    private LinearLayout rootContainer;
    private LinearLayout contentCardContainer;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        gradeId = getIntent().getIntExtra("grade", getIntent().getIntExtra("gradeId", 8));
        questions = new QuestionRepository(this).getQuestionsByGrade(gradeId);
        int size = questions != null ? questions.size() : 0;
        selectedIndices = new int[size];
        for (int i = 0; i < size; i++) {
            selectedIndices[i] = -1;
        }
        answered = new boolean[size];

        boolean vietnamese = LanguageSettings.isVietnamese(this);
        String title = (vietnamese ? "Luyện tập lớp " : "Practice grade ") + gradeId;
        rootContainer = AppUi.screen(this, title, true);

        // Language toggle bar
        LinearLayout topBar = new LinearLayout(this);
        topBar.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        Button langToggle = AppUi.button(this, vietnamese ? "EN" : "VI", false);
        langToggle.setTextSize(14);
        langToggle.setMinHeight(AppUi.dp(this, 40));
        langToggle.setMinimumHeight(AppUi.dp(this, 40));
        langToggle.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 4), AppUi.dp(this, 12), AppUi.dp(this, 4));
        langToggle.setOnClickListener(v -> {
            boolean currentVi = LanguageSettings.isVietnamese(this);
            LanguageSettings.setVietnamese(this, !currentVi);
            recreate();
        });
        topBar.addView(langToggle);
        AppUi.add(rootContainer, topBar, 0);

        // Dynamic content container where question card, choices, explanation, and buttons live
        contentCardContainer = new LinearLayout(this);
        contentCardContainer.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(rootContainer, contentCardContainer, 4);

        showQuestion(currentIndex);
    }

    private void showQuestion(int index) {
        contentCardContainer.removeAllViews();
        boolean vietnamese = LanguageSettings.isVietnamese(this);

        if (questions == null || questions.isEmpty()) {
            AppUi.add(contentCardContainer, AppUi.text(this, vietnamese ? "Không có câu hỏi nào." : "No questions available.", 16, AppUi.TEXT, false), 16);
            return;
        }

        Question q = questions.get(index);

        // Progress counter indicator ("Câu X / Y")
        TextView progressTitle = AppUi.text(this, (vietnamese ? "Câu " : "Question ") + (index + 1) + " / " + questions.size(), 15, AppUi.BLUE, true);
        AppUi.add(contentCardContainer, progressTitle, 4);

        // Question Card
        LinearLayout questionCard = AppUi.card(this);
        AppUi.add(questionCard, AppUi.text(this, (vietnamese ? "CÂU HỎI " : "QUESTION ") + (index + 1), 12, AppUi.BLUE, true), 0);
        TextView promptView = AppUi.text(this, vietnamese ? q.questionVi : q.questionEn, 18, AppUi.TEXT, true);
        AppUi.add(questionCard, promptView, 12);
        AppUi.add(contentCardContainer, questionCard, 16);

        // Choices RadioGroup
        RadioGroup choicesGroup = new RadioGroup(this);
        int[][] tintStates = new int[][]{
                new int[]{android.R.attr.state_checked}, new int[]{}
        };
        ColorStateList radioTint = new ColorStateList(tintStates, new int[]{AppUi.BLUE, AppUi.MUTED});

        for (int i = 0; i < q.options.length; i++) {
            RadioButton choice = new RadioButton(this);
            choice.setId(View.generateViewId());
            choice.setText(q.getOption(i, vietnamese));
            choice.setTextSize(16);
            choice.setTextColor(AppUi.TEXT);
            choice.setButtonTintList(radioTint);
            choice.setMinHeight(AppUi.dp(this, 52));
            choice.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12));

            StateListDrawable background = new StateListDrawable();
            if (answered[index]) {
                if (i == q.correctIndex) {
                    background.addState(new int[]{}, AppUi.background(this, Color.rgb(220, 245, 230), 14));
                    choice.setTextColor(Color.rgb(18, 90, 50));
                } else if (i == selectedIndices[index]) {
                    background.addState(new int[]{}, AppUi.background(this, Color.rgb(255, 235, 230), 14));
                    choice.setTextColor(Color.rgb(164, 78, 37));
                } else {
                    background.addState(new int[]{}, AppUi.background(this, AppUi.SURFACE, 14));
                }
                choice.setEnabled(false);
            } else {
                background.addState(new int[]{android.R.attr.state_checked}, AppUi.background(this, AppUi.LIGHT_BLUE, 14));
                background.addState(new int[]{}, AppUi.background(this, AppUi.SURFACE, 14));
            }
            choice.setBackground(background);

            if (selectedIndices[index] == i) {
                choice.setChecked(true);
            }

            RadioGroup.LayoutParams params = new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = AppUi.dp(this, 8);
            choicesGroup.addView(choice, params);
        }

        if (!answered[index]) {
            choicesGroup.setOnCheckedChangeListener((group, checkedId) -> {
                View selectedView = group.findViewById(checkedId);
                if (selectedView != null) {
                    selectedIndices[index] = group.indexOfChild(selectedView);
                }
            });
        }
        AppUi.add(contentCardContainer, choicesGroup, 8);

        // Submit button if not answered, or explanation if answered
        if (!answered[index]) {
            Button submitButton = AppUi.button(this, vietnamese ? "Nộp đáp án" : "Submit Answer", true);
            submitButton.setOnClickListener(v -> {
                int checkedId = choicesGroup.getCheckedRadioButtonId();
                if (checkedId == -1 && selectedIndices[index] == -1) {
                    Toast.makeText(this, vietnamese ? "Hãy chọn một đáp án trước." : "Please choose an answer first.", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (checkedId != -1 && selectedIndices[index] == -1) {
                    View selectedView = choicesGroup.findViewById(checkedId);
                    selectedIndices[index] = choicesGroup.indexOfChild(selectedView);
                }
                submitCurrentAnswer(index);
            });
            AppUi.add(contentCardContainer, submitButton, 20);
        } else {
            LinearLayout explanationContainer = AppUi.card(this);
            explanationContainer.setVisibility(View.VISIBLE);
            explanationContainer.setBackground(AppUi.background(this, AppUi.LIGHT_BLUE, 16));
            AppUi.add(explanationContainer, AppUi.text(this, vietnamese ? "GIẢI THÍCH CHI TIẾT" : "DETAILED EXPLANATION", 13, AppUi.BLUE, true), 0);
            AppUi.add(explanationContainer, AppUi.text(this, q.getExplanation(vietnamese), 15, AppUi.TEXT, false), 8);
            AppUi.add(contentCardContainer, explanationContainer, 16);
        }

        // Navigation row (Previous / Next)
        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setWeightSum(2);

        Button prevButton = AppUi.button(this, vietnamese ? "‹ Câu trước" : "‹ Previous", false);
        prevButton.setEnabled(index > 0);
        prevButton.setAlpha(index > 0 ? 1.0f : 0.5f);
        prevButton.setOnClickListener(v -> {
            if (index > 0) {
                currentIndex--;
                showQuestion(currentIndex);
            }
        });
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p1.rightMargin = AppUi.dp(this, 8);
        navRow.addView(prevButton, p1);

        String nextLabel = index < questions.size() - 1
                ? (vietnamese ? "Câu tiếp ›" : "Next ›")
                : (vietnamese ? "Hoàn thành" : "Finish");
        Button nextButton = AppUi.button(this, nextLabel, true);
        nextButton.setOnClickListener(v -> {
            if (!answered[index] && selectedIndices[index] == -1) {
                Toast.makeText(this, vietnamese ? "Bạn chưa chọn đáp án (có thể chuyển câu tiếp theo)." : "No answer selected yet (proceeding to next).", Toast.LENGTH_SHORT).show();
            }
            if (index < questions.size() - 1) {
                currentIndex++;
                showQuestion(currentIndex);
            } else {
                finishQuiz();
            }
        });
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        p2.leftMargin = AppUi.dp(this, 8);
        navRow.addView(nextButton, p2);

        AppUi.add(contentCardContainer, navRow, 24);
    }

    private void submitCurrentAnswer(int index) {
        int selectedIndex = selectedIndices[index];
        if (selectedIndex == -1) {
            Toast.makeText(this, LanguageSettings.isVietnamese(this)
                    ? "Hãy chọn một đáp án trước." : "Please choose an answer first.", Toast.LENGTH_SHORT).show();
            return;
        }
        Question q = questions.get(index);
        boolean correct = q.isCorrect(selectedIndex);

        answered[index] = true;

        QuizDbHelper db = new QuizDbHelper(this);
        db.saveUserAnswer(q.id, selectedIndex, correct);
        if (!correct) {
            db.saveWrongQuestion(q.id, gradeId, q.questionVi, q.questionEn, q.getCorrectAnswer(LanguageSettings.isVietnamese(this)));
        }

        Toast.makeText(this, correct ? (LanguageSettings.isVietnamese(this) ? "Chính xác!" : "Correct!")
                : (LanguageSettings.isVietnamese(this) ? "Chưa đúng." : "Incorrect."), Toast.LENGTH_SHORT).show();

        // Refresh current question view in place to show result colors and explanation card immediately
        showQuestion(index);
    }

    private void finishQuiz() {
        int correctCount = 0;
        for (int i = 0; i < questions.size(); i++) {
            if (answered[i] && selectedIndices[i] != -1 && questions.get(i).isCorrect(selectedIndices[i])) {
                correctCount++;
            }
        }

        QuizDbHelper db = new QuizDbHelper(this);
        db.saveAttempt(gradeId, correctCount, questions.size());

        boolean vi = LanguageSettings.isVietnamese(this);
        Toast.makeText(this, (vi ? "Hoàn thành bài! Điểm: " : "Quiz completed! Score: ") + correctCount + "/" + questions.size(), Toast.LENGTH_LONG).show();
        finish();
    }
}
