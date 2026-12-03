package com.vietanh.bilingualquiz;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.vietanh.bilingualquiz.ui.AdminDashboardActivity;
import com.vietanh.bilingualquiz.ui.AppUi;
import com.vietanh.bilingualquiz.ui.GradeSelectionActivity;
import com.vietanh.bilingualquiz.ui.StatisticsActivity;

public class MainActivity extends Activity {
    private static final String SETTINGS = "settings";
    private static final String LANGUAGE_KEY = "vietnamese";
    private boolean vietnamese;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vietnamese = getSharedPreferences(SETTINGS, MODE_PRIVATE).getBoolean(LANGUAGE_KEY, true);
        getWindow().setStatusBarColor(AppUi.BACKGROUND);
        getWindow().setNavigationBarColor(AppUi.BACKGROUND);
        getWindow().getDecorView().setSystemUiVisibility(0);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(AppUi.BACKGROUND);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setPadding(AppUi.dp(this, 18), AppUi.dp(this, 10), AppUi.dp(this, 18), 0);
        int contentWidth = getResources().getConfiguration().screenWidthDp > 680
                ? AppUi.dp(this, 640) : ViewGroup.LayoutParams.MATCH_PARENT;
        LinearLayout centeredContent = new LinearLayout(this);
        centeredContent.setGravity(Gravity.CENTER_HORIZONTAL);
        centeredContent.addView(screen, new LinearLayout.LayoutParams(contentWidth, ViewGroup.LayoutParams.WRAP_CONTENT));
        android.widget.ScrollView contentScroll = new android.widget.ScrollView(this);
        contentScroll.setFillViewport(true);
        contentScroll.setClipToPadding(false);
        contentScroll.addView(centeredContent);
        page.addView(contentScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(titleBox, AppUi.text(this, "Bilingual Quiz", 26, AppUi.TEXT, true), 0);
        AppUi.add(titleBox, AppUi.text(this, vietnamese ? "Ứng dụng ôn tập trắc nghiệm" : "Bilingual Practice App", 13, AppUi.MUTED, false), 2);
        Button language = AppUi.button(this, "VI / EN", false);
        language.setTextSize(12);
        language.setMinHeight(AppUi.dp(this, 42));
        language.setMinimumHeight(AppUi.dp(this, 42));
        language.setPadding(AppUi.dp(this, 10), AppUi.dp(this, 6), AppUi.dp(this, 10), AppUi.dp(this, 6));
        language.setContentDescription(vietnamese ? "Chuyển sang tiếng Anh" : "Switch to Vietnamese");
        language.setOnClickListener(view -> {
            vietnamese = !vietnamese;
            getSharedPreferences(SETTINGS, MODE_PRIVATE).edit().putBoolean(LANGUAGE_KEY, vietnamese).apply();
            recreate();
        });
        header.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        header.addView(language, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AppUi.add(screen, header, 0);

        LinearLayout hero = AppUi.card(this);
        GradientDrawable heroBackground = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(39, 63, 132), AppUi.BLUE});
        heroBackground.setCornerRadius(AppUi.dp(this, 24));
        hero.setBackground(heroBackground);
        AppUi.add(hero, AppUi.text(this, vietnamese ? "Ôn tập thông minh" : "Study smarter", 25, Color.WHITE, true), 0);
        AppUi.add(hero, AppUi.text(this, vietnamese
                ? "Hệ thống câu hỏi theo cấp học, hỗ trợ song ngữ Anh - Việt và xem giải thích chi tiết."
                : "Practice by school level with bilingual English-Vietnamese support and detailed explanations.",
                14, Color.rgb(220, 233, 248), false), 8);
        AppUi.add(screen, hero, 16);

        AppUi.add(screen, AppUi.text(this, vietnamese ? "Khám phá nổi bật" : "Discover feed", 20, AppUi.TEXT, true), 24);
        AppUi.add(screen, AppUi.text(this, vietnamese ? "Bộ câu hỏi được quan tâm và ôn tập nhiều." : "Popular sets and recommended practice.", 13, AppUi.MUTED, false), 4);
        addFeedCard(screen,
                vietnamese ? "Phổ biến" : "Trending",
                vietnamese ? "Bộ đề ôn tập Tiếng Anh lớp 5" : "Grade 5 English practice set",
                vietnamese ? "Cơ bản · 25 câu hỏi · Nội dung minh họa" : "Basic · 25 questions · Sample content",
                new int[]{Color.rgb(45, 90, 160), Color.rgb(31, 47, 82)}, 1, 5);
        addFeedCard(screen,
                vietnamese ? "Đề xuất cho bạn" : "Recommended",
                vietnamese ? "Ôn tập từ vựng & Ngữ pháp THCS" : "Lower Secondary Vocabulary & Grammar",
                vietnamese ? "Lớp 6–9 · 25 câu hỏi · Nội dung minh họa" : "Grades 6–9 · 25 questions · Sample content",
                new int[]{Color.rgb(60, 50, 120), Color.rgb(31, 47, 82)}, 6, 9);
        addFeedCard(screen,
                vietnamese ? "Thử thách cao cấp" : "Advanced Challenge",
                vietnamese ? "Luyện thi trắc nghiệm THPT Quốc gia" : "Upper Secondary National Exam Prep",
                vietnamese ? "Lớp 10–12 · 25 câu hỏi · Nội dung minh họa" : "Grades 10–12 · 25 questions · Sample content",
                new int[]{Color.rgb(40, 110, 80), Color.rgb(31, 47, 82)}, 10, 12);
        Button admin = AppUi.button(this, vietnamese ? "Quản trị" : "Admin", false);
        admin.setOnClickListener(view -> startActivity(new Intent(this, AdminDashboardActivity.class)));
        AppUi.add(screen, admin, 18);
        // Keep the feature shortcuts low on the page, leaving the central area open for future content.
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        addFeatureTile(bottomBar, vietnamese ? "Cấp học" : "Levels", vietnamese ? "Lớp 1 - 12" : "Grades 1 - 12", Color.rgb(61, 205, 151), view -> showLevelDialog());
        addFeatureTile(bottomBar, vietnamese ? "Thi thử" : "Mock test", vietnamese ? "Luyện tập" : "Practice", Color.rgb(255, 177, 92), view -> showLevelDialog());
        addFeatureTile(bottomBar, vietnamese ? "Thống kê" : "Analytics", vietnamese ? "Kết quả" : "Results", AppUi.BLUE, view -> startActivity(new Intent(this, StatisticsActivity.class)));
        addFeatureTile(bottomBar, vietnamese ? "Lịch sử" : "History", vietnamese ? "Làm bài" : "Attempts", Color.rgb(180, 140, 255), view -> startActivity(new Intent(this, com.vietanh.bilingualquiz.ui.HistoryActivity.class)));
        bottomBar.setPadding(AppUi.dp(this, 8), AppUi.dp(this, 8), AppUi.dp(this, 8), AppUi.dp(this, 6));
        GradientDrawable barBackground = AppUi.background(this, AppUi.SURFACE, 20);
        barBackground.setStroke(AppUi.dp(this, 1), AppUi.BORDER);
        bottomBar.setBackground(barBackground);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.setMargins(AppUi.dp(this, 12), 0, AppUi.dp(this, 12), AppUi.dp(this, 8));
        page.addView(bottomBar, barParams);
        setContentView(page);
        page.requestApplyInsets();
    }

    private void addFeatureTile(LinearLayout row, String title, String subtitle, int accent, android.view.View.OnClickListener listener) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(AppUi.dp(this, 2), AppUi.dp(this, 4), AppUi.dp(this, 2), AppUi.dp(this, 3));
        tile.setMinimumHeight(AppUi.dp(this, 56));
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setContentDescription(title + ", " + subtitle);
        tile.setBackground(new RippleDrawable(ColorStateList.valueOf(AppUi.LIGHT_BLUE), null, null));
        TextView icon = new TextView(this);
        icon.setText(featureIcon(title));
        icon.setTextSize(23);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setTextColor(accent);
        icon.setGravity(Gravity.CENTER);
        tile.addView(icon, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AppUi.dp(this, 30)));
        TextView label = AppUi.text(this, title, 11, AppUi.TEXT, true);
        label.setGravity(Gravity.CENTER);
        tile.addView(label);
        tile.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        params.leftMargin = AppUi.dp(this, 5);
        params.rightMargin = AppUi.dp(this, 5);
        row.addView(tile, params);
    }

    /** Adds a compact discovery card; its content is a visual placeholder until real sets are connected. */
    private void addFeedCard(LinearLayout parent, String label, String title, String detail,
                             int[] colors, int firstGrade, int lastGrade) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AppUi.dp(this, 18), AppUi.dp(this, 16), AppUi.dp(this, 18), AppUi.dp(this, 15));
        GradientDrawable background = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        background.setCornerRadius(AppUi.dp(this, 20));
        card.setBackground(background);
        card.setElevation(AppUi.dp(this, 3));

        LinearLayout topRow = new LinearLayout(this);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView marker = AppUi.text(this, feedIcon(label), 22, Color.WHITE, true);
        marker.setGravity(Gravity.CENTER);
        topRow.addView(marker, new LinearLayout.LayoutParams(AppUi.dp(this, 34), AppUi.dp(this, 34)));
        TextView badge = AppUi.text(this, label.toUpperCase(), 11, Color.WHITE, true);
        badge.setLetterSpacing(0.08f);
        badge.setGravity(Gravity.CENTER_VERTICAL);
        topRow.addView(badge, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = AppUi.text(this, "›", 25, Color.WHITE, true);
        arrow.setGravity(Gravity.CENTER);
        topRow.addView(arrow, new LinearLayout.LayoutParams(AppUi.dp(this, 26), AppUi.dp(this, 34)));
        card.addView(topRow);
        TextView heading = AppUi.text(this, title, 20, Color.WHITE, true);
        AppUi.add(card, heading, 12);
        TextView description = AppUi.text(this, vietnamese ? "Luyện tập theo chủ đề, xem kết quả và cải thiện từng ngày." : "Practice by topic, review results and improve every day.", 13, Color.rgb(241, 246, 255), false);
        AppUi.add(card, description, 5);
        TextView details = AppUi.text(this, detail, 13, Color.rgb(226, 237, 255), false);
        AppUi.add(card, details, 10);

        Button open = AppUi.button(this, vietnamese ? "Xem bộ đề" : "View set", true);
        open.setTextSize(13);
        open.setTextColor(Color.WHITE);
        open.setMinHeight(AppUi.dp(this, 40));
        open.setMinimumHeight(AppUi.dp(this, 40));
        open.setPadding(AppUi.dp(this, 14), AppUi.dp(this, 5), AppUi.dp(this, 14), AppUi.dp(this, 5));
        open.setOnClickListener(view -> {
            showLevelDialog();
        });
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        buttonParams.gravity = Gravity.END;
        buttonParams.topMargin = AppUi.dp(this, 13);
        card.addView(open, buttonParams);
        AppUi.add(parent, card, 12);
    }

    private String feedIcon(String label) {
        if (label.equals("Phổ biến") || label.equals("Trending")) return "★";
        if (label.equals("Đề xuất cho bạn") || label.equals("Recommended")) return "✦";
        return "⚡";
    }

    private String featureIcon(String title) {
        if (title.equals("Cấp học") || title.equals("Levels")) return "📚";
        if (title.equals("Thi thử") || title.equals("Mock test")) return "📝";
        if (title.equals("Thống kê") || title.equals("Analytics")) return "📊";
        return "🕘";
    }

    private void showLevelDialog() {
        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout container = AppUi.card(this);
        container.setPadding(AppUi.dp(this, 18), AppUi.dp(this, 18), AppUi.dp(this, 18), AppUi.dp(this, 18));
        AppUi.add(container, AppUi.text(this, vietnamese ? "Chọn cấp học" : "Choose level", 23, AppUi.TEXT, true), 0);
        AppUi.add(container, AppUi.text(this, vietnamese ? "Chọn cấp tương ứng để vào danh sách lớp." : "Select a level to view grades.", 15, Color.rgb(202, 214, 237), false), 6);
        addDialogOption(container, dialog, vietnamese ? "Cấp Tiểu học" : "Primary School", vietnamese ? "Lớp 1 – 5" : "Grades 1 – 5", Color.rgb(61, 205, 151), 1, 5);
        addDialogOption(container, dialog, vietnamese ? "Cấp Trung học cơ sở" : "Lower Secondary", vietnamese ? "Lớp 6 – 9" : "Grades 6 – 9", AppUi.BLUE, 6, 9);
        addDialogOption(container, dialog, vietnamese ? "Cấp Trung học phổ thông" : "Upper Secondary", vietnamese ? "Lớp 10 – 12" : "Grades 10 – 12", Color.rgb(180, 140, 255), 10, 12);
        dialog.setContentView(container);
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int dialogWidth = Math.min(AppUi.dp(this, 360), screenWidth - AppUi.dp(this, 40));
            dialog.getWindow().setLayout(dialogWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void addDialogOption(LinearLayout root, android.app.Dialog dialog, String name, String subtitle, int color, int first, int last) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setPadding(AppUi.dp(this, 16), AppUi.dp(this, 15), AppUi.dp(this, 16), AppUi.dp(this, 15));
        item.setFocusable(true);
        item.setClickable(true);
        GradientDrawable bg = AppUi.background(this, AppUi.LIGHT_BLUE, 14);
        bg.setStroke(AppUi.dp(this, 1), AppUi.BORDER);
        item.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(50, 120, 150, 255)), bg, AppUi.background(this, AppUi.LIGHT_BLUE, 14)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(info, AppUi.text(this, name, 17, AppUi.TEXT, true), 0);
        AppUi.add(info, AppUi.text(this, subtitle, 14, color, true), 3);
        item.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = AppUi.text(this, "›", 22, color, true);
        arrow.setGravity(Gravity.CENTER);
        item.addView(arrow, new LinearLayout.LayoutParams(AppUi.dp(this, 24), AppUi.dp(this, 24)));
        item.setOnClickListener(view -> {
            dialog.dismiss();
            Intent intent = new Intent(this, GradeSelectionActivity.class);
            intent.putExtra("level", name);
            intent.putExtra("firstGrade", first);
            intent.putExtra("lastGrade", last);
            startActivity(intent);
        });
        AppUi.add(root, item, 10);
    }

}
