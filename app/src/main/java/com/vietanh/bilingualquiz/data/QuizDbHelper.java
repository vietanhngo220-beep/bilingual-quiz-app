package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import com.vietanh.bilingualquiz.model.ExamAnswer;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.util.JsonQuestionValidator;

import java.util.ArrayList;
import java.util.List;

/** Stores quiz attempts, wrong questions, exam answers, user answers, questions, and db_meta safely with migration to v9. */
public class QuizDbHelper extends SQLiteOpenHelper {
    private static final String TAG = "QuizDbHelper";
    private static final String DATABASE_NAME = "bilingual_quiz.db";
    private static final int DATABASE_VERSION = 9;

    public QuizDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    public QuizDbHelper(Context context, String databaseName) {
        super(context, databaseName != null ? databaseName : DATABASE_NAME, null, DATABASE_VERSION);
    }

    // All three branches have shipped v9 databases with different optional columns.
    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (db.isReadOnly() || "1".equals(getMeta(db, "statistics_schema_v1"))) return;
        db.beginTransaction();
        try {
            if (!hasColumn(db, "questions", "difficulty_customized")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN difficulty_customized INTEGER");
            }
            if (!hasColumn(db, "attempts", "attempt_type")) {
                db.execSQL("ALTER TABLE attempts ADD COLUMN attempt_type TEXT NOT NULL DEFAULT 'legacy'");
            }
            for (String column : new String[]{"correct_answer_vi", "correct_answer_en", "explanation_vi", "explanation_en"}) {
                if (!hasColumn(db, "wrong_questions", column)) {
                    db.execSQL("ALTER TABLE wrong_questions ADD COLUMN " + column + " TEXT");
                }
            }
            db.execSQL("CREATE INDEX IF NOT EXISTS answers_by_attempt ON exam_answers(attempt_id)");
            db.execSQL("UPDATE attempts SET attempt_type='exam' WHERE attempt_type='legacy' "
                    + "AND EXISTS(SELECT 1 FROM exam_answers WHERE attempt_id=attempts.id)");
            db.execSQL("DELETE FROM wrong_questions WHERE id NOT IN "
                    + "(SELECT MAX(id) FROM wrong_questions GROUP BY grade, question_id)");
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS wrong_by_grade ON wrong_questions(grade, question_id)");
            setMeta(db, "statistics_schema_v1", "1");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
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
                "attempt_id INTEGER NOT NULL, " +
                "question_id INTEGER NOT NULL, " +
                "question_vi TEXT, question_en TEXT, " +
                "selected_answer TEXT, correct_answer TEXT, " +
                "explanation TEXT, " +
                "is_correct INTEGER NOT NULL, " +
                "is_unanswered INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE user_answers (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "question_id INTEGER NOT NULL, " +
                "selected_index INTEGER NOT NULL, " +
                "is_correct INTEGER NOT NULL, " +
                "timestamp INTEGER NOT NULL)");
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
                "difficulty TEXT DEFAULT 'medium', difficulty_customized INTEGER, " +
                "is_hidden INTEGER DEFAULT 0)");
        db.execSQL("CREATE TABLE db_meta (" +
                "\"key\" TEXT PRIMARY KEY, value TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.beginTransaction();
        try {
            boolean hadQuestionsTable = hasTable(db, "questions");

            // Ensure all 6 tables exist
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
                    "attempt_id INTEGER NOT NULL, " +
                    "question_id INTEGER NOT NULL, " +
                    "question_vi TEXT, question_en TEXT, " +
                    "selected_answer TEXT, correct_answer TEXT, " +
                    "explanation TEXT, " +
                    "is_correct INTEGER NOT NULL, " +
                    "is_unanswered INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS user_answers (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "question_id INTEGER NOT NULL, " +
                    "selected_index INTEGER NOT NULL, " +
                    "is_correct INTEGER NOT NULL, " +
                    "timestamp INTEGER NOT NULL)");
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
                    "difficulty TEXT DEFAULT 'medium', difficulty_customized INTEGER, " +
                    "is_hidden INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE IF NOT EXISTS db_meta (" +
                    "\"key\" TEXT PRIMARY KEY, value TEXT)");

            // Add missing columns safely using hasColumn
            if (!hasColumn(db, "wrong_questions", "correct_answer_vi")) {
                db.execSQL("ALTER TABLE wrong_questions ADD COLUMN correct_answer_vi TEXT");
            }
            if (!hasColumn(db, "wrong_questions", "correct_answer_en")) {
                db.execSQL("ALTER TABLE wrong_questions ADD COLUMN correct_answer_en TEXT");
            }
            if (!hasColumn(db, "wrong_questions", "explanation_vi")) {
                db.execSQL("ALTER TABLE wrong_questions ADD COLUMN explanation_vi TEXT");
            }
            if (!hasColumn(db, "wrong_questions", "explanation_en")) {
                db.execSQL("ALTER TABLE wrong_questions ADD COLUMN explanation_en TEXT");
            }

            if (!hasColumn(db, "questions", "question_en")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN question_en TEXT");
            }
            for (int j = 0; j < 4; j++) {
                if (!hasColumn(db, "questions", "option_vi_" + j)) {
                    db.execSQL("ALTER TABLE questions ADD COLUMN option_vi_" + j + " TEXT");
                }
                if (!hasColumn(db, "questions", "option_en_" + j)) {
                    db.execSQL("ALTER TABLE questions ADD COLUMN option_en_" + j + " TEXT");
                }
            }
            if (!hasColumn(db, "questions", "explanation_vi")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN explanation_vi TEXT");
            }
            if (!hasColumn(db, "questions", "explanation_en")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN explanation_en TEXT");
            }
            if (!hasColumn(db, "questions", "difficulty")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN difficulty TEXT DEFAULT 'medium'");
            }
            if (!hasColumn(db, "questions", "is_hidden")) {
                db.execSQL("ALTER TABLE questions ADD COLUMN is_hidden INTEGER DEFAULT 0");
            }

            if (hadQuestionsTable) {
                setMeta(db, "assets_seeded", "1");
            }

            // Migrate legacy data safely if questions table was present
            if (hadQuestionsTable) {
                migrateQuestionsData(db);
            }

            db.setTransactionSuccessful();
        } catch (Exception e) {
            Log.e(TAG, "Error during DB migration v" + oldVersion + " -> v" + newVersion, e);
            throw e; // MANDATORY: throw exception so SQLite transaction rolls back and user_version is NOT updated
        } finally {
            db.endTransaction();
        }
    }

    private void migrateQuestionsData(SQLiteDatabase db) {
        boolean hasOldOptions = hasColumn(db, "questions", "option_0");
        boolean hasOldExplanation = hasColumn(db, "questions", "explanation");
        boolean hasOldQuestion = hasColumn(db, "questions", "question");

        try (Cursor cursor = db.query("questions", null, null, null, null, null, null)) {
            while (cursor.moveToNext()) {
                int idIdx = cursor.getColumnIndex("id");
                if (idIdx == -1 || cursor.isNull(idIdx)) continue;
                int id = cursor.getInt(idIdx);

                ContentValues cv = new ContentValues();

                // Check question_vi / question_en
                int qViIdx = cursor.getColumnIndex("question_vi");
                int qEnIdx = cursor.getColumnIndex("question_en");
                String qVi = (qViIdx != -1 && !cursor.isNull(qViIdx)) ? cursor.getString(qViIdx) : "";
                String qEn = (qEnIdx != -1 && !cursor.isNull(qEnIdx)) ? cursor.getString(qEnIdx) : "";

                if (qVi.trim().isEmpty() && hasOldQuestion) {
                    int oldQIdx = cursor.getColumnIndex("question");
                    if (oldQIdx != -1 && !cursor.isNull(oldQIdx)) {
                        String oldQ = cursor.getString(oldQIdx);
                        String[] split = JsonQuestionValidator.splitLegacyBilingual(oldQ);
                        qVi = split[0];
                        if (qEn.trim().isEmpty()) qEn = split[1];
                    }
                }
                if (qVi.trim().isEmpty() && !qEn.trim().isEmpty()) qVi = qEn;
                if (qEn.trim().isEmpty() && !qVi.trim().isEmpty()) qEn = qVi;

                if (!qVi.isEmpty()) cv.put("question_vi", qVi);
                if (!qEn.isEmpty()) cv.put("question_en", qEn);

                // Migrate options
                for (int j = 0; j < Question.OPTION_COUNT; j++) {
                    int optViIdx = cursor.getColumnIndex("option_vi_" + j);
                    int optEnIdx = cursor.getColumnIndex("option_en_" + j);
                    String optVi = (optViIdx != -1 && !cursor.isNull(optViIdx)) ? cursor.getString(optViIdx) : "";
                    String optEn = (optEnIdx != -1 && !cursor.isNull(optEnIdx)) ? cursor.getString(optEnIdx) : "";

                    if ((optVi.trim().isEmpty() || optEn.trim().isEmpty()) && hasOldOptions) {
                        int oldOptIdx = cursor.getColumnIndex("option_" + j);
                        if (oldOptIdx != -1 && !cursor.isNull(oldOptIdx)) {
                            String oldOpt = cursor.getString(oldOptIdx);
                            String[] split = JsonQuestionValidator.splitLegacyBilingual(oldOpt);
                            if (optVi.trim().isEmpty()) optVi = split[0];
                            if (optEn.trim().isEmpty()) optEn = split[1];
                        }
                    }
                    cv.put("option_vi_" + j, optVi);
                    cv.put("option_en_" + j, optEn);
                }

                // Migrate explanation
                int expViIdx = cursor.getColumnIndex("explanation_vi");
                int expEnIdx = cursor.getColumnIndex("explanation_en");
                String expVi = (expViIdx != -1 && !cursor.isNull(expViIdx)) ? cursor.getString(expViIdx) : "";
                String expEn = (expEnIdx != -1 && !cursor.isNull(expEnIdx)) ? cursor.getString(expEnIdx) : "";

                if ((expVi.trim().isEmpty() || expEn.trim().isEmpty()) && hasOldExplanation) {
                    int oldExpIdx = cursor.getColumnIndex("explanation");
                    if (oldExpIdx != -1 && !cursor.isNull(oldExpIdx)) {
                        String oldExp = cursor.getString(oldExpIdx);
                        String[] split = JsonQuestionValidator.splitLegacyBilingual(oldExp);
                        if (expVi.trim().isEmpty()) expVi = split[0];
                        if (expEn.trim().isEmpty()) expEn = split[1];
                    }
                }
                cv.put("explanation_vi", expVi);
                cv.put("explanation_en", expEn);

                // Normalize difficulty
                int diffIdx = cursor.getColumnIndex("difficulty");
                String diff = (diffIdx != -1 && !cursor.isNull(diffIdx)) ? cursor.getString(diffIdx) : "medium";
                cv.put("difficulty", Question.normalizeDifficulty(diff));

                // Normalize is_hidden
                int hidIdx = cursor.getColumnIndex("is_hidden");
                int isHidden = (hidIdx != -1 && !cursor.isNull(hidIdx)) ? cursor.getInt(hidIdx) : 0;
                cv.put("is_hidden", isHidden);

                db.update("questions", cv, "id = ?", new String[]{String.valueOf(id)});
            }
        } catch (Exception e) {
            Log.e(TAG, "Error migrating question rows", e);
        }
    }

    public static boolean hasTable(SQLiteDatabase db, String tableName) {
        try (Cursor cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", new String[]{tableName})) {
            return cursor.moveToFirst();
        } catch (Exception e) {
            return false;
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

    // --- db_meta helper methods ---

    public static String getMeta(SQLiteDatabase db, String key) {
        try (Cursor cursor = db.query("db_meta", new String[]{"value"}, "\"key\" = ?", new String[]{key}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getString(0);
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void setMeta(SQLiteDatabase db, String key, String value) {
        try {
            ContentValues cv = new ContentValues();
            cv.put("key", key);
            cv.put("value", value);
            db.insertWithOnConflict("db_meta", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Exception e) {
            Log.e(TAG, "Error setting db_meta", e);
        }
    }

    public String getMeta(String key) {
        return getMeta(getReadableDatabase(), key);
    }

    public void setMeta(String key, String value) {
        setMeta(getWritableDatabase(), key, value);
    }

    // --- Database CRUD and Exam methods ---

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
        return getWritableDatabase().insertOrThrow("exam_answers", null, values);
    }

    public Cursor getAttemptHistory() {
        return getAttemptHistory(0);
    }

    public Cursor getAttemptHistory(int grade) {
        if (grade < 0 || grade > 12) throw new IllegalArgumentException("Invalid grade");
        return getReadableDatabase().rawQuery(
                "SELECT a.id, a.grade, a.score, a.total, a.created_at, a.attempt_type, "
                        + "EXISTS(SELECT 1 FROM exam_answers e WHERE e.attempt_id = a.id) AS has_answers "
                        + "FROM attempts a " + (grade == 0 ? "" : "WHERE a.grade=? ")
                        + "ORDER BY a.created_at DESC, a.id DESC",
                grade == 0 ? null : new String[]{String.valueOf(grade)});
    }

    public List<ExamAnswer> getExamAnswers(long attemptId) {
        List<ExamAnswer> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor cursor = db.query("exam_answers",
                new String[]{"question_id", "question_vi", "question_en", "selected_answer", "correct_answer", "explanation", "is_correct", "is_unanswered"},
                "attempt_id = ?", new String[]{String.valueOf(attemptId)}, null, null, "id ASC")) {
            while (cursor.moveToNext()) {
                ExamAnswer ans = new ExamAnswer();
                ans.questionId = cursor.getInt(0);
                ans.questionVi = cursor.getString(1);
                ans.questionEn = cursor.getString(2);
                ans.selectedAnswer = cursor.getString(3);
                ans.correctAnswer = cursor.getString(4);
                ans.explanation = cursor.getString(5);
                ans.isCorrect = cursor.getInt(6) == 1;
                ans.isUnanswered = cursor.getInt(7) == 1;
                list.add(ans);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error reading exam answers", e);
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
        return getInt("SELECT COUNT(*) FROM questions WHERE COALESCE(is_hidden, 0) = 0");
    }

    public int getAllQuestionRowCount() {
        return getInt("SELECT COUNT(*) FROM questions");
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
