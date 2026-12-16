package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Stores quiz attempts, wrong questions, questions, and user answers safely with separate VI/EN fields. */
public class QuizDbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "bilingual_quiz.db";
    private static final int DATABASE_VERSION = 7;

    public QuizDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE attempts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE wrong_questions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, " +
                "grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, " +
                "correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, " +
                "explanation_vi TEXT, explanation_en TEXT, " +
                "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE questions (" +
                "id INTEGER PRIMARY KEY, " +
                "grade INTEGER NOT NULL, " +
                "subject TEXT, " +
                "question_vi TEXT NOT NULL, " +
                "question_en TEXT, " +
                "option_vi_0 TEXT, option_vi_1 TEXT, option_vi_2 TEXT, option_vi_3 TEXT, " +
                "option_en_0 TEXT, option_en_1 TEXT, option_en_2 TEXT, option_en_3 TEXT, " +
                "correct_index INTEGER NOT NULL, " +
                "explanation_vi TEXT, explanation_en TEXT, " +
                "is_hidden INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE user_answers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "question_id INTEGER NOT NULL, " +
                "selected_index INTEGER NOT NULL, " +
                "is_correct INTEGER NOT NULL, " +
                "timestamp INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE wrong_questions ADD COLUMN correct_answer_vi TEXT");
            db.execSQL("ALTER TABLE wrong_questions ADD COLUMN correct_answer_en TEXT");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE wrong_questions ADD COLUMN explanation_vi TEXT");
            db.execSQL("ALTER TABLE wrong_questions ADD COLUMN explanation_en TEXT");
        }
        // Ensure table exists with new separate VI/EN option columns
        db.execSQL("CREATE TABLE IF NOT EXISTS attempts (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS wrong_questions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, " +
                "grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, " +
                "correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, " +
                "explanation_vi TEXT, explanation_en TEXT, " +
                "created_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS questions (" +
                "id INTEGER PRIMARY KEY, " +
                "grade INTEGER NOT NULL, " +
                "subject TEXT, " +
                "question_vi TEXT NOT NULL, " +
                "question_en TEXT, " +
                "option_vi_0 TEXT, option_vi_1 TEXT, option_vi_2 TEXT, option_vi_3 TEXT, " +
                "option_en_0 TEXT, option_en_1 TEXT, option_en_2 TEXT, option_en_3 TEXT, " +
                "correct_index INTEGER NOT NULL, " +
                "explanation_vi TEXT, explanation_en TEXT, " +
                "is_hidden INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE IF NOT EXISTS user_answers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "question_id INTEGER NOT NULL, " +
                "selected_index INTEGER NOT NULL, " +
                "is_correct INTEGER NOT NULL, " +
                "timestamp INTEGER NOT NULL)");

        // Try adding new columns if upgrading from v6 or lower
        try {
            db.execSQL("ALTER TABLE questions ADD COLUMN option_vi_0 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_vi_1 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_vi_2 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_vi_3 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_en_0 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_en_1 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_en_2 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN option_en_3 TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN explanation_vi TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN explanation_en TEXT");
            db.execSQL("ALTER TABLE questions ADD COLUMN is_hidden INTEGER DEFAULT 0");
        } catch (Exception ignored) {}
    }

    public long saveAttempt(int grade, int score, int total) {
        ContentValues values = new ContentValues();
        values.put("grade", grade);
        values.put("score", score);
        values.put("total", total);
        values.put("created_at", System.currentTimeMillis());
        return getWritableDatabase().insert("attempts", null, values);
    }

    public long saveWrongQuestion(int questionId, int grade, String questionVi,
                                  String questionEn, String correctAnswer) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("wrong_questions", "question_id = ?", new String[]{String.valueOf(questionId)});
        ContentValues values = new ContentValues();
        values.put("question_id", questionId);
        values.put("grade", grade);
        values.put("question_vi", questionVi);
        values.put("question_en", questionEn);
        values.put("correct_answer", correctAnswer);
        values.put("created_at", System.currentTimeMillis());
        return db.insert("wrong_questions", null, values);
    }

    public long saveUserAnswer(int questionId, int selectedIndex, boolean isCorrect) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("user_answers", "question_id = ?", new String[]{String.valueOf(questionId)});
        ContentValues values = new ContentValues();
        values.put("question_id", questionId);
        values.put("selected_index", selectedIndex);
        values.put("is_correct", isCorrect ? 1 : 0);
        values.put("timestamp", System.currentTimeMillis());
        return db.insert("user_answers", null, values);
    }

    public int getTotalQuestionCount() {
        return getInt("SELECT COUNT(*) FROM questions WHERE is_hidden = 0");
    }

    public int getAttemptCount() {
        return getInt("SELECT COUNT(*) FROM attempts");
    }

    public int getTotalScore() {
        return getInt("SELECT COALESCE(SUM(score), 0) FROM attempts");
    }

    public double getAverageScore() {
        Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT COALESCE(AVG(CAST(score AS REAL)), 0) FROM attempts", null);
        double value = 0;
        if (cursor.moveToFirst()) value = cursor.getDouble(0);
        cursor.close();
        return value;
    }

    public int getHighestScore() {
        return getInt("SELECT COALESCE(MAX(score), 0) FROM attempts");
    }

    private int getInt(String query) {
        Cursor cursor = getReadableDatabase().rawQuery(query, null);
        int value = 0;
        if (cursor.moveToFirst()) value = cursor.getInt(0);
        cursor.close();
        return value;
    }

    public Cursor getWrongQuestions() {
        return getReadableDatabase().query(
                "wrong_questions",
                new String[]{"question_id", "grade", "question_vi", "question_en", "correct_answer"},
                null, null, null, null, "created_at DESC");
    }
}
