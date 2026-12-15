package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Stores quiz attempts and questions answered incorrectly. */
public class QuizDbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "bilingual_quiz.db";
    // Keep the schema compatible when switching between main and the statistics branch.
    // Keep this higher than databases created by the other development branches.
    private static final int DATABASE_VERSION = 7;

    public QuizDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE attempts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL, attempt_type TEXT NOT NULL DEFAULT 'legacy')");
        db.execSQL("CREATE TABLE wrong_questions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, " +
                "grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, " +
                "correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, " +
                "explanation_vi TEXT, explanation_en TEXT, " +
                "created_at INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Older development builds could have created a partial database. Ensure the
        // base tables exist before applying column migrations.
        db.execSQL("CREATE TABLE IF NOT EXISTS attempts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, " +
                "score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS wrong_questions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, " +
                "grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, " +
                "correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, " +
                "explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
        if (oldVersion < 7) {
            addColumnIfMissing(db, "attempts", "attempt_type", "TEXT NOT NULL DEFAULT 'legacy'");
        }
        if (oldVersion < 2) {
            addColumnIfMissing(db, "wrong_questions", "correct_answer_vi", "TEXT");
            addColumnIfMissing(db, "wrong_questions", "correct_answer_en", "TEXT");
        }
        if (oldVersion < 3) {
            addColumnIfMissing(db, "wrong_questions", "explanation_vi", "TEXT");
            addColumnIfMissing(db, "wrong_questions", "explanation_en", "TEXT");
        }
    }

    private void addColumnIfMissing(SQLiteDatabase db, String table, String column, String type) {
        try {
            db.execSQL("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        } catch (android.database.sqlite.SQLiteException ignored) {
            // The column already exists in databases created by newer branches.
        }
    }

    public long saveAttempt(int grade, int score, int total) {
        return saveAttempt(grade, score, total, "legacy");
    }

    public long savePracticeAttempt(int grade, int correct, int total) {
        return saveAttempt(grade, correct, total, "practice");
    }

    public long saveExamAttempt(int grade, int correct, int total) {
        return saveAttempt(grade, correct, total, "exam");
    }

    private long saveAttempt(int grade, int score, int total, String attemptType) {
        ContentValues values = new ContentValues();
        values.put("attempt_type", attemptType);
        values.put("grade", grade);
        values.put("score", score);
        values.put("total", total);
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insertOrThrow("attempts", null, values);
    }

    public android.database.Cursor getAttemptHistory() {
        return getAttemptHistory(0);
    }

    /** Grade 0 returns all attempts; grades 1–12 return only that grade. */
    public android.database.Cursor getAttemptHistory(int grade) {
        if (grade < 0 || grade > 12) {
            throw new IllegalArgumentException("Grade must be 0 or between 1 and 12");
        }
        return getReadableDatabase().query(
                "attempts",
                new String[]{"grade", "score", "total", "created_at"},
                grade == 0 ? null : "grade = ?",
                grade == 0 ? null : new String[]{String.valueOf(grade)},
                null, null, "created_at DESC, id DESC");
    }
}
