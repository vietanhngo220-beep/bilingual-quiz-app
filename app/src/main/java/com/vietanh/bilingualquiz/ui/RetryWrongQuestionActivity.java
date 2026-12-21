package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.database.sqlite.SQLiteException;
import android.util.Log;

import java.util.Objects;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.data.WrongQuestionRepository;
import com.vietanh.bilingualquiz.model.Question;

/** Lets the learner retry one saved wrong question and updates the wrong list. */
public class RetryWrongQuestionActivity extends Activity {
    private Question question;
    private int grade;
    private RadioGroup choices;
    private boolean vi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vi = LanguageSettings.isVietnamese(this);
        int questionId = getIntent().getIntExtra("questionId", -1);
        grade = getIntent().getIntExtra("grade", 0);
        for (Question candidate : new QuestionRepository(this).getSampleQuestions(grade)) {
            if (candidate.id == questionId
                    && Objects.equals(candidate.questionVi, getIntent().getStringExtra("questionVi"))
                    && Objects.equals(candidate.questionEn, getIntent().getStringExtra("questionEn"))) {
                question = candidate;
                break;
            }
        }
        if (question == null) {
            Toast.makeText(this, vi ? "Không tìm thấy dữ liệu câu hỏi." : "Question data is unavailable.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        render();
    }

    private void render() {
        android.widget.LinearLayout screen = AppUi.screen(this,
                vi ? "Làm lại câu sai" : "Retry wrong question", true);
        AppUi.add(screen, AppUi.text(this, vi ? question.questionVi : question.questionEn,
                20, AppUi.TEXT, true), 12);
        choices = new RadioGroup(this);
        for (int i = 0; i < Question.OPTION_COUNT; i++) {
            RadioButton choice = new RadioButton(this);
            choice.setId(View.generateViewId());
            choice.setText(question.getOption(i, vi));
            choice.setTextSize(16);
            choice.setTextColor(AppUi.TEXT);
            choice.setMinHeight(AppUi.dp(this, 56));
            choice.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 10),
                    AppUi.dp(this, 12), AppUi.dp(this, 10));
            choices.addView(choice, new RadioGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        AppUi.add(screen, choices, 18);
        Button submit = AppUi.button(this, vi ? "Kiểm tra đáp án" : "Check answer", true);
        submit.setOnClickListener(view -> submit());
        AppUi.add(screen, submit, 22);
    }

    private void submit() {
        int checkedId = choices.getCheckedRadioButtonId();
        if (checkedId == -1) {
            Toast.makeText(this, vi ? "Hãy chọn một đáp án trước." : "Choose an answer first.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        boolean correct = question.isCorrect(choices.indexOfChild(findViewById(checkedId)));
        try (WrongQuestionRepository database = new WrongQuestionRepository(this)) {
            database.recordRetry(question.id, grade, correct);
        } catch (SQLiteException error) {
            Log.e("RetryWrongQuestion", "Could not update wrong questions", error);
            Toast.makeText(this, vi ? "Không thể cập nhật danh sách câu sai."
                    : "Could not update wrong questions.", Toast.LENGTH_LONG).show();
            return;
        }
        String title = correct ? (vi ? "Chính xác!" : "Correct!") : (vi ? "Chưa đúng" : "Incorrect");
        String message = (correct ? (vi ? "Câu hỏi đã được xóa khỏi danh sách câu sai." : "Removed from wrong questions.")
                : (vi ? "Câu hỏi vẫn được giữ lại để ôn tập thêm." : "The question stays for more practice."))
                + "\n\n" + (vi ? "Đáp án đúng: " : "Correct answer: ") + question.getCorrectAnswer(vi)
                + "\n\n" + question.getExplanation(vi);
        new AlertDialog.Builder(this).setTitle(title).setMessage(message)
                .setPositiveButton(vi ? "Đóng" : "Close", (dialog, which) -> finish()).show();
    }
}
