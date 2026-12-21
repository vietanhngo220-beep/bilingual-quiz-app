package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Button;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.LinearLayout;
import com.vietanh.bilingualquiz.data.WrongQuestionRepository;
import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.Question;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class WrongQuestionsActivity extends Activity {
    private static final String SELECTED_GRADE = StatisticsActivity.SELECTED_GRADE;
    private boolean vi;
    private int selectedGrade;
    private LinearLayout questionList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vi = LanguageSettings.isVietnamese(this);
        selectedGrade = savedInstanceState == null ? getIntent().getIntExtra(SELECTED_GRADE, 0)
                : savedInstanceState.getInt(SELECTED_GRADE, 0);
        LinearLayout screen = AppUi.screen(this, vi ? "Câu cần ôn" : "Questions to review", true);
        LinearLayout filterCard = AppUi.card(this);
        AppUi.add(filterCard, AppUi.text(this, vi ? "Lọc theo lớp" : "Filter by grade",
                14, AppUi.MUTED, true), 0);
        AppUi.add(screen, filterCard, 20);

        String[] grades = new String[13];
        grades[0] = vi ? "Tất cả lớp" : "All grades";
        for (int grade = 1; grade <= 12; grade++) {
            grades[grade] = (vi ? "Lớp " : "Grade ") + grade;
        }
        Spinner gradeFilter = new Spinner(this);
        gradeFilter.setContentDescription(vi ? "Lọc theo lớp" : "Filter by grade");
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, grades);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        gradeFilter.setAdapter(adapter);
        gradeFilter.setSelection(selectedGrade);
        gradeFilter.setMinimumHeight(AppUi.dp(this, 48));
        AppUi.add(filterCard, gradeFilter, 4);

        questionList = new LinearLayout(this);
        questionList.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(screen, questionList, 4);
        gradeFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedGrade = position;
                showWrongQuestions();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        showWrongQuestions();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(SELECTED_GRADE, selectedGrade);
        super.onSaveInstanceState(outState);
    }

    private void showWrongQuestions() {
        questionList.removeAllViews();
        WrongQuestionRepository database = new WrongQuestionRepository(this);
        Map<Integer, List<Question>> sourceByGrade = new HashMap<>();
        QuestionRepository repository = new QuestionRepository(this);
        try (Cursor cursor = database.getWrongQuestions(selectedGrade)) {
            int number = 1;
            while (cursor.moveToNext()) {
                LinearLayout card = AppUi.card(this);
                AppUi.add(card, AppUi.text(this,
                        number + ". " + (vi ? "Lớp " : "Grade ") + cursor.getInt(1),
                        14, AppUi.BLUE, true), 0);
                AppUi.add(card, AppUi.text(this,
                        vi ? cursor.getString(2) : cursor.getString(3),
                        18, AppUi.TEXT, true), 12);
                String answer = getSavedAnswer(cursor, repository, sourceByGrade);
                String explanation = getSavedExplanation(cursor, repository, sourceByGrade);
                String questionText = vi ? cursor.getString(2) : cursor.getString(3);
                Button details = AppUi.button(this,
                        vi ? "Xem đáp án và giải thích" : "View answer and explanation", false);
                details.setOnClickListener(view -> new AlertDialog.Builder(this)
                        .setTitle(vi ? "Chi tiết câu hỏi" : "Question details")
                        .setMessage(questionText + "\n\n"
                                + (vi ? "Đáp án đúng: " : "Correct answer: ") + answer
                                + "\n\n" + (vi ? "Giải thích: " : "Explanation: ") + explanation)
                        .setPositiveButton(vi ? "Đóng" : "Close", null).show());
                AppUi.add(card, details, 16);
                Button retry = AppUi.button(this,
                        vi ? "Làm lại câu này" : "Retry this question", true);
                int questionId = cursor.getInt(0);
                int questionGrade = cursor.getInt(1);
                String questionVi = cursor.getString(2);
                String questionEn = cursor.getString(3);
                retry.setOnClickListener(view -> startActivity(new android.content.Intent(this,
                        RetryWrongQuestionActivity.class)
                        .putExtra("questionId", questionId)
                        .putExtra("grade", questionGrade)
                        .putExtra("questionVi", questionVi)
                        .putExtra("questionEn", questionEn)));
                // A saved prompt may outlive an edit, deletion or bank replacement.
                if (!sourceByGrade.containsKey(questionGrade)) {
                    sourceByGrade.put(questionGrade, repository.getSampleQuestions(questionGrade));
                }
                boolean available = false;
                for (Question candidate : sourceByGrade.get(questionGrade)) {
                    if (candidate.id == questionId && Objects.equals(candidate.questionVi, questionVi)
                            && Objects.equals(candidate.questionEn, questionEn)) {
                        available = true;
                        break;
                    }
                }
                if (!available) {
                    AppUi.add(card, AppUi.text(this, vi ? "Câu gốc đã thay đổi hoặc không còn hiển thị."
                            : "This question has changed or is no longer available.", 14, AppUi.MUTED, false), 8);
                    retry.setText(vi ? "Bỏ khỏi danh sách ôn" : "Remove from review");
                    retry.setOnClickListener(view -> new AlertDialog.Builder(this)
                            .setMessage(vi ? "Bỏ câu này khỏi danh sách ôn?" : "Remove this question from review?")
                            .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                            .setPositiveButton(vi ? "Bỏ" : "Remove", (dialog, which) -> {
                                try (WrongQuestionRepository saved = new WrongQuestionRepository(this)) {
                                    saved.deleteWrongQuestion(questionId, questionGrade);
                                }
                                showWrongQuestions();
                            }).show());
                }
                AppUi.add(card, retry, 10);
                AppUi.add(questionList, card, 12);
                number++;
            }

            if (number == 1) {
                LinearLayout empty = AppUi.card(this);
                AppUi.add(empty, AppUi.text(this, selectedGrade == 0
                        ? (vi ? "Chưa có câu cần ôn.\nCác câu sai hoặc bỏ trống sẽ xuất hiện ở đây."
                                : "No questions to review.\nIncorrect or skipped questions will appear here.")
                        : (vi ? "Chưa có câu cần ôn cho lớp " + selectedGrade + "."
                                : "No questions to review for grade " + selectedGrade + "."),
                        16, AppUi.MUTED, false), 0);
                AppUi.add(questionList, empty, 12);
            }
        } finally {
            database.close();
        }
    }

    private String getSavedExplanation(Cursor cursor, QuestionRepository repository,
                                       Map<Integer, List<Question>> sourceByGrade) {
        String saved = cursor.getString(vi ? 7 : 8);
        if (saved != null && !saved.trim().isEmpty()) return saved;
        int grade = cursor.getInt(1);
        if (!sourceByGrade.containsKey(grade)) {
            sourceByGrade.put(grade, repository.getSampleQuestions(grade));
        }
        for (Question source : sourceByGrade.get(grade)) {
            if (source.id == cursor.getInt(0) && source.grade == grade
                    && Objects.equals(source.questionVi, cursor.getString(2))
                    && Objects.equals(source.questionEn, cursor.getString(3))
                    && (Objects.equals(source.getCorrectAnswer(true), cursor.getString(5))
                        || Objects.equals(source.getCorrectAnswer(false), cursor.getString(6))
                        || Objects.equals(source.getCorrectAnswer(true) + " / " + source.getCorrectAnswer(false), cursor.getString(4))
                        || Objects.equals(source.getCorrectAnswer(true), cursor.getString(4))
                        || Objects.equals(source.getCorrectAnswer(false), cursor.getString(4)))) {
                String explanation = source.getExplanation(vi);
                if (!explanation.trim().isEmpty()) return explanation;
            }
        }
        return vi ? "Chưa có giải thích bằng tiếng Việt cho câu hỏi này."
                : "No English explanation is available for this question.";
    }

    private String getSavedAnswer(Cursor cursor, QuestionRepository repository,
                                  Map<Integer, List<Question>> sourceByGrade) {
        String translated = cursor.getString(vi ? 5 : 6);
        if (translated != null && !translated.isEmpty()) {
            return translated;
        }

        // Version 1 stored a single language. Recover only from the same question and answer.
        String legacy = cursor.getString(4);
        int grade = cursor.getInt(1);
        if (!sourceByGrade.containsKey(grade)) {
            sourceByGrade.put(grade, repository.getSampleQuestions(grade));
        }
        for (Question source : sourceByGrade.get(grade)) {
            if (source.id == cursor.getInt(0) && source.grade == grade
                    && Objects.equals(source.questionVi, cursor.getString(2))
                    && Objects.equals(source.questionEn, cursor.getString(3))
                    && legacy != null
                    && (legacy.equals(source.getCorrectAnswer(true) + " / " + source.getCorrectAnswer(false))
                            || legacy.equals(source.getCorrectAnswer(true))
                            || legacy.equals(source.getCorrectAnswer(false)))) {
                return source.getCorrectAnswer(vi);
            }
        }
        // Keep unknown old data intact instead of guessing a translation.
        return legacy == null ? "" : legacy;
    }
}
