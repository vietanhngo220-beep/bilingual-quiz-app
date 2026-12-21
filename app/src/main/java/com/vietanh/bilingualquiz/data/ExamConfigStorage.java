package com.vietanh.bilingualquiz.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Lưu cấu hình đề thi thử mặc định do Admin thiết lập cho từng lớp (1-12). */
public class ExamConfigStorage {
    private static final String PREF_NAME = "admin_exam_config";

    public static class GradeExamConfig {
        public final int grade;
        public final int defaultCount;
        public final int defaultMinutes;
        public final boolean isPublished;

        public GradeExamConfig(int grade, int defaultCount, int defaultMinutes, boolean isPublished) {
            this.grade = grade;
            this.defaultCount = defaultCount;
            this.defaultMinutes = defaultMinutes;
            this.isPublished = isPublished;
        }
    }

    public static GradeExamConfig getConfig(Context context, int grade) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int count = prefs.getInt("grade_" + grade + "_count", 5);
        int minutes = prefs.getInt("grade_" + grade + "_minutes", 5);
        boolean published = prefs.getBoolean("grade_" + grade + "_published", true);
        return new GradeExamConfig(grade, count, minutes, published);
    }

    public static void saveConfig(Context context, int grade, int defaultCount, int defaultMinutes, boolean isPublished) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putInt("grade_" + grade + "_count", defaultCount)
                .putInt("grade_" + grade + "_minutes", defaultMinutes)
                .putBoolean("grade_" + grade + "_published", isPublished)
                .apply();
    }
}
