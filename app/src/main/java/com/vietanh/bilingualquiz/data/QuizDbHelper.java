package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.vietanh.bilingualquiz.model.ExamAnswer;

import java.util.ArrayList;
import java.util.List;

/** Stores quiz attempts, exam answers, wrong questions, questions, and user answers (unified v8). */
public class QuizDbHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "bilingual_quiz.db";
    private static final int DATABASE_VERSION = 8;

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
        db.execSQL("CREATE TABLE exam_answers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "attempt_id INTEGER NOT NULL, question_id INTEGER NOT NULL, " +
                "question_vi TEXT, question_en TEXT, " +
                "selected_answer TEXT, correct_answer TEXT, explanation TEXT, " +
                "is_correct INTEGER NOT NULL, is_unanswered INTEGER NOT NULL)");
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
                "difficulty TEXT DEFAULT 'medium', " +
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
        db.beginTransaction();
        try {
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
            db.execSQL("CREATE TABLE IF NOT EXISTS exam_answers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "attempt_id INTEGER NOT NULL, question_id INTEGER NOT NULL, " +
                    "question_vi TEXT, question_en TEXT, " +
                    "selected_answer TEXT, correct_answer TEXT, explanation TEXT, " +
                    "is_correct INTEGER NOT NULL, is_unanswered INTEGER NOT NULL)");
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
                    "difficulty TEXT DEFAULT 'medium', " +
                    "is_hidden INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE IF NOT EXISTS user_answers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "question_id INTEGER NOT NULL, " +
                    "selected_index INTEGER NOT NULL, " +
                    "is_correct INTEGER NOT NULL, " +
                    "timestamp INTEGER NOT NULL)");

            String[] textCols = {
                    "option_vi_0", "option_vi_1", "option_vi_2", "option_vi_3",
                    "option_en_0", "option_en_1", "option_en_2", "option_en_3",
                    "explanation_vi", "explanation_en"
            };
            for (String col : textCols) {
                if (!hasColumn(db, "questions", col)) {
                    db.execSQL("ALTER TABLE questions ADD COLUMN " + col + " TEXT");
                }
            }
            if (!hasColumn(db, "questions", "difficulty")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN difficulty TEXT DEFAULT 'medium'");
            }
            if (!hasColumn(db, "questions", "is_hidden")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN is_hidden INTEGER DEFAULT 0");
            }

            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e("QuizDbHelper", "Error during migration", e);
        } finally {
            db.endTransaction();
        }
    }

    public static boolean hasColumn(SQLiteDatabase db, String tableName, String columnName) {
        boolean exists = false;
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(" + tableName + ")", null)) {
            int nameIdx = cursor.getColumnIndex("name");
            if (nameIdx != -1) {
                while (cursor.moveToNext()) {
                    if (columnName.equalsIgnoreCase(cursor.getString(nameIdx))) {
                        exists = true;
                        break;
                    }
                }
            }
        } catch (Exception ignored) {}
        return exists;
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

    public long saveExamAnswer(long attemptId, ExamAnswer ans) {
        ContentValues values = new ContentValues();
        values.put("attempt_id", attemptId);
        values.put("question_id", ans.questionId);
        values.put("question_vi", ans.questionVi);
        values.put("question_en", ans.questionEn);
        values.put("selected_answer", ans.selectedAnswer);
        values.put("correct_answer", ans.correctAnswer);
        values.put("explanation", ans.explanation);
        values.put("is_correct", ans.isCorrect ? 1 : 0);
        values.put("is_unanswered", ans.isUnanswered ? 1 : 0);
        return getWritableDatabase().insert("exam_answers", null, values);
    }

    public Cursor getAttemptHistory() {
        return getReadableDatabase().query(
                "attempts",
                new String[]{"id", "grade", "score", "total", "created_at"},
                null, null, null, null, "created_at DESC");
    }

    public List<ExamAnswer> getExamAnswers(long attemptId) {
        List<ExamAnswer> list = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                "exam_answers",
                new String[]{"question_id", "question_vi", "question_en",
                        "selected_answer", "correct_answer", "explanation",
                        "is_correct", "is_unanswered"},
                "attempt_id = ?", new String[]{String.valueOf(attemptId)},
                null, null, "id ASC")) {
            while (c.moveToNext()) {
                list.add(new ExamAnswer(
                        c.getInt(0), c.getString(1), c.getString(2),
                        c.getString(3), c.getString(4), c.getString(5),
                        c.getInt(6) == 1, c.getInt(7) == 1));
            }
        }
        return list;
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