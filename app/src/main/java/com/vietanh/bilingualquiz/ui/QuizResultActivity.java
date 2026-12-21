package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.MainActivity;

public class QuizResultActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean vi = LanguageSettings.isVietnamese(this);

        int grade = getIntent().getIntExtra("grade", 8);
        int score = getIntent().getIntExtra("score", 0);
        int total = getIntent().getIntExtra("total", 25);
        int unanswered = getIntent().getIntExtra("unanswered", 0);
        int incorrect = total - score - unanswered;
        if (incorrect < 0) incorrect = 0;

        LinearLayout screen = AppUi.screen(this, vi ? "Kết quả bài làm" : "Quiz Results", false);

        AppUi.add(screen, AppUi.text(this,
                (vi ? "Ôn tập lớp " : "Practice Grade ") + grade,
                16, AppUi.MUTED, false), 4);

        // Score Card
        LinearLayout scoreCard = AppUi.card(this);
        scoreCard.setBackground(AppUi.background(this, AppUi.BLUE, 20));
        AppUi.add(scoreCard, AppUi.text(this, vi ? "ĐIỂM SỐ CỦA BẠN" : "YOUR SCORE", 13, Color.rgb(219, 233, 249), true), 0);
        TextView scoreValue = AppUi.text(this, score + " / " + total, 40, Color.WHITE, true);
        scoreValue.setGravity(Gravity.CENTER);
        AppUi.add(scoreCard, scoreValue, 12);
        AppUi.add(screen, scoreCard, 20);

        // Breakdown Card
        LinearLayout breakdownCard = AppUi.card(this);
        AppUi.add(breakdownCard, AppUi.text(this, vi ? "Chi tiết kết quả" : "Score Breakdown", 18, AppUi.TEXT, true), 0);

        addRow(breakdownCard, vi ? "Số câu làm đúng:" : "Correct answers:", String.valueOf(score), AppUi.GREEN, false);
        addRow(breakdownCard, vi ? "Số câu làm sai:" : "Incorrect answers:", String.valueOf(incorrect), Color.rgb(164, 78, 37), true);
        addRow(breakdownCard, vi ? "Số câu chưa làm:" : "Unanswered questions:", String.valueOf(unanswered), AppUi.MUTED, true);

        AppUi.add(screen, breakdownCard, 16);

        // Home Button
        Button homeButton = AppUi.button(this, vi ? "Về trang chủ" : "Home", true);
        homeButton.setOnClickListener(v -> {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
        AppUi.add(screen, homeButton, 28);
    }

    private void addRow(LinearLayout parent, String label, String value, int valueColor, boolean divider) {
        if (divider) {
            View line = new View(this);
            line.setBackgroundColor(AppUi.BORDER);
            LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, AppUi.dp(this, 1));
            lineParams.setMargins(0, AppUi.dp(this, 12), 0, AppUi.dp(this, 12));
            parent.addView(line, lineParams);
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView labelView = AppUi.text(this, label, 15, AppUi.MUTED, false);
        TextView valueView = AppUi.text(this, value, 18, valueColor, true);

        row.addView(labelView, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(valueView);
        parent.addView(row);
    }
}
