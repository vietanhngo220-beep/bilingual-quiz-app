package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuizDbHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistoryActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean vi = LanguageSettings.isVietnamese(this);
        LinearLayout screen = AppUi.screen(this, vi ? "Lịch sử làm bài" : "Exam History", true);
        AppUi.add(screen, AppUi.text(this,
                vi ? "Danh sách các lần làm bài đã lưu." : "Your saved quiz and exam attempts.",
                15, AppUi.MUTED, false), 6);

        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
        int count = 0;

        try (QuizDbHelper db = new QuizDbHelper(this);
             Cursor cursor = db.getAttemptHistory()) {
            while (cursor.moveToNext()) {
                long attemptId = cursor.getLong(0);
                int grade = cursor.getInt(1);
                int score = cursor.getInt(2);
                int total = cursor.getInt(3);
                long createdAt = cursor.getLong(4);

                double score10 = total > 0 ? (score * 10.0 / total) : 0;
                LinearLayout card = AppUi.card(this);
                AppUi.add(card, AppUi.text(this,
                        (vi ? "Lớp " : "Grade ") + grade + " • " + fmt.format(new Date(createdAt)),
                        14, AppUi.BLUE, true), 0);
                AppUi.add(card, AppUi.text(this,
                        String.format(Locale.US, "%s: %d/%d (%.1f/10)",
                                vi ? "Kết quả" : "Score", score, total, score10),
                        17, AppUi.TEXT, true), 8);

                if (cursor.getInt(cursor.getColumnIndexOrThrow("has_answers")) != 0) {
                    Button reviewBtn = AppUi.button(this, vi ? "Xem chi tiết" : "Review", false);
                    reviewBtn.setMinHeight(AppUi.dp(this, 42));
                    reviewBtn.setMinimumHeight(AppUi.dp(this, 42));
                    reviewBtn.setOnClickListener(v -> {
                        Intent intent = new Intent(this, ReviewActivity.class);
                        intent.putExtra("attemptId", attemptId);
                        startActivity(intent);
                    });
                    AppUi.add(card, reviewBtn, 12);
                } else {
                    AppUi.add(card, AppUi.text(this,
                            vi ? "Lượt này chỉ lưu điểm." : "Only the score was saved.",
                            14, AppUi.MUTED, false), 12);
                }

                AppUi.add(screen, card, count == 0 ? 20 : 12);
                count++;
            }
        }

        if (count == 0) {
            LinearLayout empty = AppUi.card(this);
            AppUi.add(empty, AppUi.text(this,
                    vi ? "Chưa có lịch sử thi nào" : "No exam history yet",
                    18, AppUi.TEXT, true), 0);
            AppUi.add(empty, AppUi.text(this,
                    vi ? "Hãy hoàn thành một bài thi thử để xem lại tại đây."
                            : "Complete a mock exam to see your history here.",
                    14, AppUi.MUTED, false), 8);
            AppUi.add(screen, empty, 20);
        }
    }
}
