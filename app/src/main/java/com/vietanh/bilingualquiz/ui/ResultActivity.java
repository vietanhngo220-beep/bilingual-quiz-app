
package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.MainActivity;

import java.util.Locale;

public class ResultActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean vi = LanguageSettings.isVietnamese(this);

        long attemptId = getIntent().getLongExtra("attemptId", -1);
        int grade = getIntent().getIntExtra("grade", 8);
        int total = getIntent().getIntExtra("total", 0);
        int correct = getIntent().getIntExtra("correct", 0);
        int wrong = getIntent().getIntExtra("wrong", 0);
        int unanswered = getIntent().getIntExtra("unanswered", 0);
        double percentage = getIntent().getDoubleExtra("percentage", 0);
        double score10 = getIntent().getDoubleExtra("score10", 0);
        boolean autoSubmitted = getIntent().getBooleanExtra("autoSubmitted", false);

        LinearLayout screen = AppUi.screen(this, vi ? "Kết quả thi thử" : "Exam Result", true);

        if (autoSubmitted) {
            AppUi.add(screen, AppUi.text(this,
                    vi ? "Bài thi đã được tự động nộp khi hết giờ."
                            : "This exam was auto-submitted when time expired.",
                    14, Color.rgb(198, 40, 40), true), 6);
        }

        // Thẻ điểm tổng quan
        LinearLayout scoreCard = AppUi.card(this);
        scoreCard.setBackground(AppUi.background(this, AppUi.BLUE, 20));
        AppUi.add(scoreCard, AppUi.text(this,
                (vi ? "Lớp " : "Grade ") + grade + " • " + (vi ? "Điểm quy đổi" : "Score"),
                14, Color.rgb(219, 233, 249), false), 0);
        AppUi.add(scoreCard, AppUi.text(this,
                String.format(Locale.US, "%.1f / 10", score10),
                36, Color.WHITE, true), 8);
        AppUi.add(scoreCard, AppUi.text(this,
                String.format(Locale.US, "%.0f%% (%d/%d)", percentage, correct, total),
                15, Color.WHITE, false), 6);
        AppUi.add(screen, scoreCard, 18);

        // Chi tiết đúng / sai / bỏ trống
        LinearLayout detailCard = AppUi.card(this);
        AppUi.add(detailCard, AppUi.text(this,
                (vi ? "Số câu đúng: " : "Correct: ") + correct,
                16, AppUi.GREEN, true), 0);
        AppUi.add(detailCard, AppUi.text(this,
                (vi ? "Số câu sai: " : "Wrong: ") + wrong,
                16, Color.rgb(198, 40, 40), true), 10);
        AppUi.add(detailCard, AppUi.text(this,
                (vi ? "Bỏ trống: " : "Unanswered: ") + unanswered,
                16, AppUi.MUTED, false), 10);
        AppUi.add(screen, detailCard, 14);

        // Nút xem lại từng câu
        Button reviewBtn = AppUi.button(this, vi ? "Xem lại bài làm" : "Review Answers", true);
        reviewBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, ReviewActivity.class);
            intent.putExtra("attemptId", attemptId);
            startActivity(intent);
        });
        AppUi.add(screen, reviewBtn, 20);

        Button homeBtn = AppUi.button(this, vi ? "Quay về trang chủ" : "Back to Home", false);
        homeBtn.setOnClickListener(v -> goHome());
        AppUi.add(screen, homeBtn, 12);
    }

    @Override
    public void onBackPressed() {
        goHome();
    }

    private void goHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}