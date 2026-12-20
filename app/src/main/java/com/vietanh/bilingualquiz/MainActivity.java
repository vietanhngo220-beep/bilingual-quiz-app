package com.vietanh.bilingualquiz;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.ui.AdminActivity;
import com.vietanh.bilingualquiz.ui.AppUi;
import com.vietanh.bilingualquiz.ui.GradeSelectionActivity;
import com.vietanh.bilingualquiz.ui.HistoryActivity;
import com.vietanh.bilingualquiz.ui.StatisticsActivity;
import com.vietanh.bilingualquiz.ui.TestConfigActivity;

public class MainActivity extends Activity {
    private boolean vietnamese;
    private QuestionRepository repository;
    private TextView totalQuestionsText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        vietnamese = LanguageSettings.isVietnamese(this);
        repository = new QuestionRepository(this);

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

        ScrollView contentScroll = new ScrollView(this);
        contentScroll.setFillViewport(true);
        contentScroll.setClipToPadding(false);
        contentScroll.addView(centeredContent);
        page.addView(contentScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Header: Tiêu đề + Nút Admin + Nút đổi ngôn ngữ VI/EN
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        AppUi.add(titleBox, AppUi.text(this, "Bilingual Quiz", 26, AppUi.TEXT, true), 0);
        AppUi.add(titleBox, AppUi.text(this, vietnamese ? "Ứng dụng ôn tập trắc nghiệm" : "Bilingual Practice App", 13, AppUi.MUTED, false), 2);

        Button adminBtn = AppUi.button(this, "Admin", false);
        adminBtn.setTextSize(12);
        adminBtn.setMinHeight(AppUi.dp(this, 42));
        adminBtn.setMinimumHeight(AppUi.dp(this, 42));
        adminBtn.setPadding(AppUi.dp(this, 10), AppUi.dp(this, 6), AppUi.dp(this, 10), AppUi.dp(this, 6));
        adminBtn.setOnClickListener(view -> startActivity(new Intent(this, AdminActivity.class)));
        LinearLayout.LayoutParams adminParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        adminParams.rightMargin = AppUi.dp(this, 6);

        Button language = AppUi.button(this, vietnamese ? "VI / EN" : "EN / VI", false);
        language.setTextSize(12);
        language.setMinHeight(AppUi.dp(this, 42));
        language.setMinimumHeight(AppUi.dp(this, 42));
        language.setPadding(AppUi.dp(this, 10), AppUi.dp(this, 6), AppUi.dp(this, 10), AppUi.dp(this, 6));
        language.setContentDescription(vietnamese ? "Chuyển sang tiếng Anh" : "Switch to Vietnamese");
        language.setOnClickListener(view -> {
            boolean currentVi = LanguageSettings.isVietnamese(this);
            LanguageSettings.setVietnamese(this, !currentVi);
            recreate();
        });

        header.addView(titleBox, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        header.addView(adminBtn, adminParams);
        header.addView(language, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AppUi.add(screen, header, 0);

        // Hero Card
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

        totalQuestionsText = AppUi.text(this, (vietnamese ? "Tổng số câu hỏi: " : "Total questions: ") + repository.getTotalQuestionCount(), 13, Color.rgb(220, 233, 248), true);
        AppUi.add(hero, totalQuestionsText, 8);

        AppUi.add(screen, hero, 16);

        // Danh sách cấp học
        AppUi.add(screen, AppUi.text(this, vietnamese ? "Khám phá nổi bật" : "Discover feed", 20, AppUi.TEXT, true), 24);
        AppUi.add(screen, AppUi.text(this, vietnamese ? "Chọn cấp học để bắt đầu luyện tập." : "Choose a school level to start practising.", 13, AppUi.MUTED, false), 4);
        addLevelCard(screen, vietnamese ? "Cấp tiểu học" : "Primary school", 1, 5,
                new int[]{Color.rgb(45, 90, 160), Color.rgb(31, 47, 82)});
        addLevelCard(screen, vietnamese ? "Cấp trung học cơ sở" : "Lower secondary school", 6, 9,
                new int[]{Color.rgb(60, 50, 120), Color.rgb(31, 47, 82)});
        addLevelCard(screen, vietnamese ? "Cấp trung học phổ thông" : "Upper secondary school", 10, 12,
                new int[]{Color.rgb(40, 110, 80), Color.rgb(31, 47, 82)});

        // Bottom Bar: Đã kích hoạt đầy đủ Thi thử và Lịch sử
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        addFeatureTile(bottomBar, "📚", vietnamese ? "Cấp học" : "Levels",
                vietnamese ? "Lớp 1 - 12" : "Grades 1 - 12", Color.rgb(61, 205, 151), view -> showLevelDialog());
        addFeatureTile(bottomBar, "📝", vietnamese ? "Thi thử" : "Mock test",
                vietnamese ? "Tính giờ" : "Timed", Color.rgb(255, 177, 92), view -> startActivity(new Intent(this, TestConfigActivity.class)));
        addFeatureTile(bottomBar, "📊", vietnamese ? "Thống kê" : "Analytics",
                vietnamese ? "Kết quả" : "Results", AppUi.BLUE, view -> startActivity(new Intent(this, StatisticsActivity.class)));
        addFeatureTile(bottomBar, "🕘", vietnamese ? "Lịch sử" : "History",
                vietnamese ? "Bài đã thi" : "Attempts", Color.rgb(180, 140, 255), view -> startActivity(new Intent(this, HistoryActivity.class)));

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

    @Override
    protected void onResume() {
        super.onResume();
        if (LanguageSettings.isVietnamese(this) != vietnamese) {
            recreate();
        } else if (repository != null && totalQuestionsText != null) {
            totalQuestionsText.setText((vietnamese ? "Tổng số câu hỏi: " : "Total questions: ") + repository.getTotalQuestionCount());
        }
    }

    private void addFeatureTile(LinearLayout row, String symbol, String title, String subtitle, int accent, View.OnClickListener listener) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(AppUi.dp(this, 2), AppUi.dp(this, 4), AppUi.dp(this, 2), AppUi.dp(this, 3));
        tile.setMinimumHeight(AppUi.dp(this, 56));
        boolean available = listener != null;
        tile.setEnabled(available);
        tile.setFocusable(available);
        tile.setAlpha(available ? 1f : 0.55f);
        tile.setContentDescription(title + ", " + subtitle);
        tile.setBackground(new RippleDrawable(ColorStateList.valueOf(AppUi.LIGHT_BLUE), null, null));
        TextView icon = new TextView(this);
        icon.setText(symbol);
        icon.setTextSize(23);
        icon.setTypeface(null, Typeface.BOLD);
        icon.setTextColor(accent);
        icon.setGravity(Gravity.CENTER);
        tile.addView(icon, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AppUi.dp(this, 30)));
        TextView label = AppUi.text(this, title, 11, AppUi.TEXT, true);
        label.setGravity(Gravity.CENTER);
        tile.addView(label);
        if (available) tile.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        params.leftMargin = AppUi.dp(this, 5);
        params.rightMargin = AppUi.dp(this, 5);
        row.addView(tile, params);
    }

    private void addLevelCard(LinearLayout parent, String title, int first, int last, int[] colors) {
        LinearLayout card = AppUi.card(this);
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        shape.setCornerRadius(AppUi.dp(this, 20));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(AppUi.LIGHT_BLUE), shape, null));
        card.setMinimumHeight(AppUi.dp(this, 108));
        card.setGravity(Gravity.CENTER_VERTICAL);

        String range = (vietnamese ? "Lớp " : "Grades ") + first + "–" + last;
        AppUi.add(card, AppUi.text(this, title, 20, Color.WHITE, true), 0);
        AppUi.add(card, AppUi.text(this, range, 14, Color.rgb(226, 237, 255), false), 6);
        card.setContentDescription(title + ", " + range);
        card.setFocusable(true);
        card.setOnClickListener(view -> openGradeSelection(title, first, last));
        AppUi.add(parent, card, 12);
    }

    private void showLevelDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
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
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int dialogWidth = Math.min(AppUi.dp(this, 360), screenWidth - AppUi.dp(this, 40));
            dialog.getWindow().setLayout(dialogWidth, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private void addDialogOption(LinearLayout root, Dialog dialog, String name, String subtitle, int color, int first, int last) {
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
            openGradeSelection(name, first, last);
        });
        AppUi.add(root, item, 10);
    }

    private void openGradeSelection(String level, int first, int last) {
        Intent intent = new Intent(this, GradeSelectionActivity.class);
        intent.putExtra("level", level);
        intent.putExtra("firstGrade", first);
        intent.putExtra("lastGrade", last);
        startActivity(intent);
    }
}