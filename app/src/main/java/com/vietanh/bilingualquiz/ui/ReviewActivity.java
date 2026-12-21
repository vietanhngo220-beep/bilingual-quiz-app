package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuizDbHelper;
import com.vietanh.bilingualquiz.model.ExamAnswer;

import java.util.List;

public class ReviewActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean vi = LanguageSettings.isVietnamese(this);
        long attemptId = getIntent().getLongExtra("attemptId", -1);

        LinearLayout screen = AppUi.screen(this, vi ? "Xem lại bài làm" : "Review Exam", true);

        List<ExamAnswer> answers;
        try (QuizDbHelper db = new QuizDbHelper(this)) {
            answers = db.getExamAnswers(attemptId);
        }

        if (answers.isEmpty()) {
            LinearLayout empty = AppUi.card(this);
            AppUi.add(empty, AppUi.text(this,
                    vi ? "Không có dữ liệu chi tiết cho lượt thi này."
                            : "No detailed answers saved for this attempt.",
                    15, AppUi.MUTED, false), 0);
            AppUi.add(screen, empty, 20);
            return;
        }

        for (int i = 0; i < answers.size(); i++) {
            ExamAnswer a = answers.get(i);
            LinearLayout card = AppUi.card(this);

            String statusLabel;
            int statusColor;
            if (a.isCorrect) {
                statusLabel = vi ? "ĐÚNG" : "CORRECT";
                statusColor = AppUi.GREEN;
            } else if (a.isUnanswered) {
                statusLabel = vi ? "BỎ TRỐNG" : "UNANSWERED";
                statusColor = AppUi.MUTED;
            } else {
                statusLabel = vi ? "SAI" : "WRONG";
                statusColor = Color.rgb(198, 40, 40);
            }

            AppUi.add(card, AppUi.text(this,
                    (vi ? "Câu " : "Question ") + (i + 1) + " • " + statusLabel,
                    13, statusColor, true), 0);

            AppUi.add(card, AppUi.text(this,
                    vi ? a.questionVi : a.questionEn,
                    17, AppUi.TEXT, true), 8);

            String chosenText = a.isUnanswered
                    ? (vi ? "(Chưa trả lời)" : "(Not answered)")
                    : a.selectedAnswer;
            AppUi.add(card, AppUi.text(this,
                    (vi ? "Bạn chọn: " : "Your answer: ") + chosenText,
                    15, statusColor, false), 10);

            AppUi.add(card, AppUi.text(this,
                    (vi ? "Đáp án đúng: " : "Correct answer: ") + a.correctAnswer,
                    15, AppUi.GREEN, true), 6);

            if (a.explanation != null && !a.explanation.trim().isEmpty()) {
                AppUi.add(card, AppUi.text(this,
                        (vi ? "Giải thích: " : "Explanation: ") + a.explanation,
                        14, AppUi.MUTED, false), 8);
            }
            AppUi.add(screen, card, i == 0 ? 18 : 12);
        }
    }
}
