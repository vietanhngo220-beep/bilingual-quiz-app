package com.vietanh.bilingualquiz.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared colors, spacing and controls for programmatic app screens. */
public final class AppUi {
    // Dark study dashboard palette inspired by Material 3 surfaces and vibrant accents.
    public static final int BACKGROUND = Color.rgb(10, 17, 35);
    public static final int SURFACE = Color.rgb(19, 29, 53);
    public static final int BLUE = Color.rgb(132, 177, 255);
    public static final int SCORE_PANEL = Color.rgb(35, 70, 145);
    public static final int ERROR = Color.rgb(255, 157, 149);
    public static final int TEXT = Color.rgb(244, 247, 255);
    public static final int MUTED = Color.rgb(157, 170, 200);
    public static final int BORDER = Color.rgb(40, 56, 89);
    public static final int GREEN = Color.rgb(61, 205, 151);
    public static final int LIGHT_BLUE = Color.rgb(31, 47, 82);

    private AppUi() { }

    /** Installs the common page shell and returns the content area for each member's screen. */
    public static LinearLayout screen(android.app.Activity activity, String title, boolean withBack) {
        activity.getWindow().setStatusBarColor(BACKGROUND);
        activity.getWindow().setNavigationBarColor(BACKGROUND);
        activity.getWindow().getDecorView().setSystemUiVisibility(0);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(BACKGROUND);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        if (withBack) {
            LinearLayout toolbar = new LinearLayout(activity);
            toolbar.setGravity(Gravity.CENTER_VERTICAL);
            toolbar.setPadding(dp(activity, 20), dp(activity, 4), dp(activity, 20), 0);
            boolean vi = com.vietanh.bilingualquiz.LanguageSettings.isVietnamese(activity);
            Button back = button(activity, vi ? "Quay lại" : "Back", false);
            back.setTextSize(14);
            back.setIncludeFontPadding(false);
            back.setMinHeight(dp(activity, 48));
            back.setMinimumHeight(dp(activity, 48));
            back.setPadding(dp(activity, 12), dp(activity, 8), dp(activity, 14), dp(activity, 8));
            back.setCompoundDrawablesRelative(backIcon(activity), null, null, null);
            back.setCompoundDrawablePadding(dp(activity, 6));
            back.setContentDescription(vi ? "Quay lại màn hình trước" : "Go back to the previous screen");
            back.setBackground(new RippleDrawable(ColorStateList.valueOf(Color.argb(45, 120, 150, 255)),
                    background(activity, LIGHT_BLUE, 12),
                    background(activity, SURFACE, 12)));
            back.setOnClickListener(view -> activity.finish());
            toolbar.addView(back, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            page.addView(toolbar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(true);
        LinearLayout center = new LinearLayout(activity);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        center.setPadding(dp(activity, 18), dp(activity, 10), dp(activity, 18), dp(activity, 28));
        scroll.addView(center);
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        int width = activity.getResources().getConfiguration().screenWidthDp > 680
                ? dp(activity, 640) : ViewGroup.LayoutParams.MATCH_PARENT;
        center.addView(content, new LinearLayout.LayoutParams(width, ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView pageTitle = text(activity, title, 26, TEXT, true);
        pageTitle.setLetterSpacing(0.01f);
        add(content, pageTitle, 8);
        page.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        activity.setContentView(page);
        page.requestApplyInsets();
        return content;
    }

    private static android.graphics.drawable.Drawable backIcon(Context context) {
        android.graphics.Path path = new android.graphics.Path();
        path.moveTo(20, 11);
        path.lineTo(7.83f, 11);
        path.lineTo(13.42f, 5.41f);
        path.lineTo(12, 4);
        path.lineTo(4, 12);
        path.lineTo(12, 20);
        path.lineTo(13.41f, 18.59f);
        path.lineTo(7.83f, 13);
        path.lineTo(20, 13);
        path.close();
        android.graphics.drawable.ShapeDrawable icon = new android.graphics.drawable.ShapeDrawable(
                new android.graphics.drawable.shapes.PathShape(path, 24, 24));
        icon.getPaint().setColor(BLUE);
        icon.getPaint().setAntiAlias(true);
        icon.setBounds(0, 0, dp(context, 20), dp(context, 20));
        return icon;
    }

    public static void add(LinearLayout parent, android.view.View child, int topDp) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(parent.getContext(), topDp);
        parent.addView(child, params);
    }

    public static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static TextView text(Context context, String label, int size, int color,
                                boolean bold) {
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        text.setLineSpacing(dp(context, 2), 1.0f);
        return text;
    }

    public static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(context, 16);
        card.setPadding(padding, padding, padding, padding);
        GradientDrawable shape = background(context, SURFACE, 20);
        shape.setStroke(dp(context, 1), BORDER);
        card.setBackground(shape);
        card.setElevation(dp(context, 2));
        return card;
    }

    /** Radius is expressed in dp, like the spacing helpers in this class. */
    public static GradientDrawable background(Context context, int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radius));
        return drawable;
    }

    public static Button button(Context context, String label, boolean primary) {
        Button button = new Button(context);
        button.setText(label);
        button.setTextSize(16);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(primary ? SURFACE : BLUE);
        button.setAllCaps(false);
        button.setSingleLine(false);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(context, 54));
        button.setMinimumHeight(dp(context, 54));
        int side = dp(context, context.getResources().getConfiguration().screenWidthDp < 380 ? 8 : 14);
        button.setPadding(side, dp(context, 12), side, dp(context, 12));
        GradientDrawable shape = background(context, primary ? BLUE : LIGHT_BLUE, 14);
        int ripple = primary ? Color.argb(60, 255, 255, 255) : Color.argb(45, 120, 150, 255);
        button.setStateListAnimator(null);
        button.setElevation(dp(context, 2));
        button.setBackgroundTintList(null);
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), shape,
                background(context, SURFACE, 14)));
        button.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return button;
    }
}
