package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import com.vietanh.bilingualquiz.model.Question;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

/** Stores one review item per grade and question. A borrowed helper stays open. */
public final class WrongQuestionRepository implements AutoCloseable {
    private final QuizDbHelper helper;
    private final boolean ownsHelper;

    public WrongQuestionRepository(Context context) {
        helper = new QuizDbHelper(context);
        ownsHelper = true;
    }

    public WrongQuestionRepository(QuizDbHelper helper) {
        this.helper = helper;
        ownsHelper = false;
    }

    @Override public void close() {
        if (ownsHelper) helper.close();
    }

    public long saveWrongQuestion(Question q) {
        return saveWrongQuestion(q.id, q.grade, q.questionVi, q.questionEn,
                q.getCorrectAnswer(true), q.getCorrectAnswer(false),
                q.getExplanation(true), q.getExplanation(false));
    }

    public void recordRetry(int questionId, int grade, boolean correct) {
        if (correct) deleteWrongQuestion(questionId, grade);
    }

    public long saveWrongQuestion(int questionId, int grade, String questionVi,
                                  String questionEn, String correctAnswer) {
        return saveWrongQuestionValues(questionId, grade, questionVi, questionEn,
                correctAnswer, null, null);
    }

    public long saveWrongQuestion(int questionId, int grade, String questionVi,
                                  String questionEn, String correctAnswerVi, String correctAnswerEn) {
        return saveWrongQuestionValues(questionId, grade, questionVi, questionEn,
                correctAnswerVi, correctAnswerVi, correctAnswerEn);
    }

    public long saveWrongQuestion(int questionId, int grade, String questionVi,
                                  String questionEn, String correctAnswerVi, String correctAnswerEn,
                                  String explanationVi, String explanationEn) {
        return saveWrongQuestionValues(questionId, grade, questionVi, questionEn,
                correctAnswerVi, correctAnswerVi, correctAnswerEn, explanationVi, explanationEn);
    }

    private long saveWrongQuestionValues(int questionId, int grade, String questionVi,
                                         String questionEn, String legacyAnswer,
                                         String correctAnswerVi, String correctAnswerEn) {
        return saveWrongQuestionValues(questionId, grade, questionVi, questionEn,
                legacyAnswer, correctAnswerVi, correctAnswerEn, null, null);
    }

    private long saveWrongQuestionValues(int questionId, int grade, String questionVi,
                                         String questionEn, String legacyAnswer,
                                         String correctAnswerVi, String correctAnswerEn,
                                         String explanationVi, String explanationEn) {
        ContentValues values = new ContentValues();
        values.put("question_id", questionId);
        values.put("grade", grade);
        values.put("question_vi", questionVi);
        values.put("question_en", questionEn);
        values.put("correct_answer", legacyAnswer);
        if (correctAnswerVi != null) values.put("correct_answer_vi", correctAnswerVi);
        if (correctAnswerEn != null) values.put("correct_answer_en", correctAnswerEn);
        if (explanationVi != null) values.put("explanation_vi", explanationVi);
        if (explanationEn != null) values.put("explanation_en", explanationEn);
        values.put("created_at", System.currentTimeMillis());
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            long rowId = -1;
            try (android.database.Cursor existing = db.query("wrong_questions", new String[]{"id"},
                    "question_id = ? AND grade = ?",
                    new String[]{String.valueOf(questionId), String.valueOf(grade)},
                    null, null, "id DESC", "1")) {
                if (existing.moveToFirst()) rowId = existing.getLong(0);
            }
            long result;
            if (rowId >= 0) {
                db.update("wrong_questions", values, "id = ?", new String[]{String.valueOf(rowId)});
                result = rowId;
            } else {
                result = db.insertOrThrow("wrong_questions", null, values);
            }
            db.setTransactionSuccessful();
            return result;
        } finally {
            db.endTransaction();
        }
    }

    public android.database.Cursor getWrongQuestions() {
        return getWrongQuestions(0);
    }

    /** Grade 0 returns all wrong answers; grades 1–12 filter by grade. */
    public android.database.Cursor getWrongQuestions(int grade) {
        if (grade < 0 || grade > 12) {
            throw new IllegalArgumentException("Grade must be 0 or between 1 and 12");
        }
        return helper.getReadableDatabase().query(
                "wrong_questions",
                new String[]{"question_id", "grade", "question_vi", "question_en", "correct_answer",
                        "correct_answer_vi", "correct_answer_en", "explanation_vi", "explanation_en"},
                "id IN (SELECT MAX(id) FROM wrong_questions GROUP BY grade, question_id)"
                        + (grade == 0 ? "" : " AND grade = ?"),
                grade == 0 ? null : new String[]{String.valueOf(grade)},
                null, null, "created_at DESC, id DESC");
    }

    /** Removes a wrong-question entry after the learner answers it correctly. */
    public int deleteWrongQuestion(int questionId, int grade) {
        return helper.getWritableDatabase().delete("wrong_questions",
                "question_id = ? AND grade = ?",
                new String[]{String.valueOf(questionId), String.valueOf(grade)});
    }
}
