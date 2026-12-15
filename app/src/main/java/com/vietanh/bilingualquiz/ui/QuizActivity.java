package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.content.res.ColorStateList;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.util.Log;
import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.data.QuizDbHelper;
import com.vietanh.bilingualquiz.data.WrongQuestionRepository;
import com.vietanh.bilingualquiz.model.Question;

public class QuizActivity extends Activity {
    private static final String TAG = "QuizActivity";
    int grade;
    int score = 0;
    Question question;
    LinearLayout root;
    TextView title, prompt;
    RadioGroup choices;
    Button submit;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        grade = getIntent().getIntExtra("grade", 8);
        showQuestion();
    }

    private void showQuestion() {
        question = new QuestionRepository(this).getSampleQuestions(grade).get(0);
        boolean vietnamese = LanguageSettings.isVietnamese(this);
        root = AppUi.screen(this, (vietnamese ? "Ôn tập lớp " : "Practice grade ") + grade, true);
        AppUi.add(root, AppUi.text(this, vietnamese ? "Chọn một đáp án rồi nộp bài."
                : "Choose one answer, then submit.", 15, AppUi.MUTED, false), 8);

        LinearLayout questionCard = AppUi.card(this);
        AppUi.add(questionCard, AppUi.text(this, vietnamese ? "CÂU HỎI" : "QUESTION",
                12, AppUi.BLUE, true), 0);
        prompt = AppUi.text(this, vietnamese ? question.questionVi : question.questionEn,
                20, AppUi.TEXT, true);
        AppUi.add(questionCard, prompt, 12);
        AppUi.add(root, questionCard, 20);

        choices = new RadioGroup(this);
        int[][] tintStates = new int[][]{
                new int[]{android.R.attr.state_checked}, new int[]{}
        };
        ColorStateList radioTint = new ColorStateList(tintStates,
                new int[]{AppUi.BLUE, AppUi.MUTED});
        for (int index = 0; index < question.options.length; index++) {
            RadioButton choice = new RadioButton(this);
            choice.setId(View.generateViewId());
            choice.setText(question.getOption(index, vietnamese));
            choice.setTextSize(16);
            choice.setTextColor(AppUi.TEXT);
            choice.setButtonTintList(radioTint);
            choice.setMinHeight(AppUi.dp(this, 56));
            choice.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12),
                    AppUi.dp(this, 12), AppUi.dp(this, 12));
            StateListDrawable background = new StateListDrawable();
            background.addState(new int[]{android.R.attr.state_checked},
                    AppUi.background(this, AppUi.LIGHT_BLUE, 14));
            background.addState(new int[]{}, AppUi.background(this, AppUi.SURFACE, 14));
            choice.setBackground(background);
            RadioGroup.LayoutParams params = new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.topMargin = AppUi.dp(this, 10);
            choices.addView(choice, params);
        }
        AppUi.add(root, choices, 8);

        submit = AppUi.button(this, vietnamese ? "Nộp bài" : "Submit", true);
        submit.setOnClickListener(view -> submitAnswer());
        AppUi.add(root, submit, 24);
    }

    private void submitAnswer() {
        int checkedId = choices.getCheckedRadioButtonId();
        if (checkedId == -1) {
            Toast.makeText(this, LanguageSettings.isVietnamese(this)
                    ? "Hãy chọn một đáp án trước." : "Choose an answer first.", Toast.LENGTH_SHORT).show();
            return;
        }
        RadioButton selected = findViewById(checkedId);
        int selectedIndex = choices.indexOfChild(selected);
        boolean correct = question.isCorrect(selectedIndex);
        score = correct ? 1 : 0;

        try (QuizDbHelper database = new QuizDbHelper(this)) {
            android.database.sqlite.SQLiteDatabase db = database.getWritableDatabase();
            db.beginTransaction();
            try {
                database.savePracticeAttempt(grade, score, 1);
                if (!correct) {
                    new WrongQuestionRepository(database).saveWrongQuestion(question.id, grade, question.questionVi,
                            question.questionEn, question.getCorrectAnswer(true),
                            question.getCorrectAnswer(false), question.getExplanation(true),
                            question.getExplanation(false));
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (Exception databaseError) {
            Log.e(TAG, "Could not save quiz history", databaseError);
            // Keep the answer result visible even if a stale local database cannot save.
            Toast.makeText(this, LanguageSettings.isVietnamese(this)
                    ? "Không thể lưu lịch sử, nhưng kết quả vẫn được hiển thị."
                    : "History could not be saved, but the result will still be shown.",
                    Toast.LENGTH_LONG).show();
            showResult(correct);
            return;
        }
        Toast.makeText(this, (LanguageSettings.isVietnamese(this)
                ? "Đã lưu kết quả: " : "Result saved: ") + score + "/1", Toast.LENGTH_LONG).show();
        showResult(correct);
    }

    private void showResult(boolean correct) {
        boolean vietnamese = LanguageSettings.isVietnamese(this);
        String status = correct
                ? (vietnamese ? "Chính xác!" : "Correct!")
                : (vietnamese ? "Chưa đúng" : "Incorrect");
        String answer = vietnamese
                ? "Đáp án đúng: " + question.getCorrectAnswer(true)
                : "Correct answer: " + question.getCorrectAnswer(false);
        String explanation = vietnamese
                ? question.getExplanation(true) : question.getExplanation(false);

        String message = answer;
        if (explanation != null && !explanation.trim().isEmpty()) {
            message += "\n\n" + (vietnamese ? "Giải thích: " : "Explanation: ") + explanation;
        }
        new AlertDialog.Builder(this)
                .setTitle(status)
                .setMessage(message)
                .setPositiveButton(vietnamese ? "Quay lại" : "Back", (dialog, which) -> finish())
                .setOnDismissListener(dialog -> {
                    if (!isFinishing()) finish();
                })
                .show();
        choices.setEnabled(false);
        for (int i = 0; i < choices.getChildCount(); i++) {
            choices.getChildAt(i).setEnabled(false);
        }
        submit.setEnabled(false);
    }
}
