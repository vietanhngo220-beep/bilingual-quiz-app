package com.vietanh.bilingualquiz.data;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

public final class StatisticsRepository {
    private final Context context;

    public StatisticsRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public long[] attemptsByGrade() {
        long[] counts = new long[12];
        try (QuizDbHelper helper = new QuizDbHelper(context);
             Cursor rows = helper.getReadableDatabase().rawQuery(
                     "SELECT grade, COUNT(*) FROM attempts WHERE grade BETWEEN 1 AND 12 GROUP BY grade", null)) {
            while (rows.moveToNext()) counts[rows.getInt(0) - 1] = rows.getLong(1);
        }
        return counts;
    }

    public Summary getAdminSummary(int grade) {
        if (grade < 0 || grade > 12) throw new IllegalArgumentException("Invalid grade");
        String filter = grade == 0 ? "" : " WHERE grade = ?";
        String[] args = grade == 0 ? null : new String[]{String.valueOf(grade), String.valueOf(grade)};
        try (QuizDbHelper helper = new QuizDbHelper(context)) {
            SQLiteDatabase db = helper.getReadableDatabase();
            try (Cursor result = db.rawQuery(
                    "SELECT COUNT(CASE WHEN attempt_type = 'practice' THEN 1 END), " +
                    "COUNT(CASE WHEN attempt_type = 'exam' THEN 1 END), " +
                    "COUNT(CASE WHEN attempt_type NOT IN ('practice', 'exam') THEN 1 END), " +
                    "COALESCE(AVG(CASE WHEN total > 0 THEN 10.0 * score / total END), 0), " +
                    "COALESCE(100.0 * SUM(score) / NULLIF(SUM(total), 0), 0), " +
                    "(SELECT COUNT(*) FROM (SELECT grade, question_id FROM wrong_questions" +
                    filter + " GROUP BY grade, question_id)) " +
                    "FROM attempts" + filter, args)) {
                if (!result.moveToFirst()) throw new IllegalStateException("Missing aggregate row");
                return new Summary(result.getLong(0), result.getLong(1), result.getLong(2),
                        result.getDouble(3), result.getDouble(4), result.getLong(5));
            }
        }
    }

    public static final class Summary {
        public final long practice;
        public final long exams;
        public final long legacy;
        public final double average;
        public final double accuracy;
        public final long pendingWrong;

        private Summary(long practice, long exams, long legacy, double average,
                        double accuracy, long pendingWrong) {
            this.practice = practice;
            this.exams = exams;
            this.legacy = legacy;
            this.average = average;
            this.accuracy = accuracy;
            this.pendingWrong = pendingWrong;
        }
    }
}
