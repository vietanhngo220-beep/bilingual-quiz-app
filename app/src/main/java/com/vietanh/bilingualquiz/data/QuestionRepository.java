package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.util.JsonQuestionValidator;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class QuestionRepository {
    private static final String TAG = "QuestionRepository";
    private final Context context;
    private final QuizDbHelper dbHelper;

    public QuestionRepository(Context context) {
        this.context = context.getApplicationContext();
        this.dbHelper = new QuizDbHelper(this.context);
    }

    public void importQuestionsFromAssetsIfNeeded() {
        try {
            InputStream is = context.getAssets().open("questions_sample.json");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            is.close();

            String jsonStr = sb.toString();
            JsonQuestionValidator.ValidationResult result = JsonQuestionValidator.validate(jsonStr);
            if (!result.isValid) {
                Log.e(TAG, "JSON validation failed: " + result.errors);
                return;
            }

            JSONObject jsonObject = new JSONObject(jsonStr);
            JSONArray jsonArray = jsonObject.getJSONArray("questions");

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    ContentValues values = new ContentValues();
                    values.put("id", obj.optInt("id"));
                    values.put("grade", obj.optInt("grade"));
                    values.put("subject", obj.optString("subject", "General"));
                    values.put("question_vi", obj.optString("questionVi"));
                    values.put("question_en", obj.optString("questionEn"));

                    JSONArray optArray = obj.optJSONArray("options");
                    if (optArray != null) {
                        for (int j = 0; j < Math.min(optArray.length(), Question.OPTION_COUNT); j++) {
                            values.put("option_" + j, optArray.optString(j, ""));
                        }
                    }
                    values.put("correct_index", obj.optInt("correctIndex", 0));
                    values.put("explanation", obj.optString("explanation", ""));

                    db.insertWithOnConflict("questions", null, values, SQLiteDatabase.CONFLICT_IGNORE);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error importing questions from assets", e);
        }
    }

    public List<Question> getQuestionsByGrade(int grade) {
        importQuestionsFromAssetsIfNeeded();
        List<Question> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query("questions", null, "grade = ?",
                new String[]{String.valueOf(grade)}, null, null, null)) {
            while (cursor.moveToNext()) {
                Question q = new Question();
                q.id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                q.grade = cursor.getInt(cursor.getColumnIndexOrThrow("grade"));
                q.subject = cursor.getString(cursor.getColumnIndexOrThrow("subject"));
                q.questionVi = cursor.getString(cursor.getColumnIndexOrThrow("question_vi"));
                q.questionEn = cursor.getString(cursor.getColumnIndexOrThrow("question_en"));

                q.options = new String[Question.OPTION_COUNT];
                for (int j = 0; j < Question.OPTION_COUNT; j++) {
                    q.options[j] = cursor.getString(cursor.getColumnIndexOrThrow("option_" + j));
                }
                q.correctIndex = cursor.getInt(cursor.getColumnIndexOrThrow("correct_index"));
                q.explanation = cursor.getString(cursor.getColumnIndexOrThrow("explanation"));
                list.add(q);
            }
        }

        if (list.isEmpty()) {
            Question q = new Question();
            q.id = 1;
            q.grade = grade;
            q.subject = "General";
            q.questionVi = "Mẫu câu hỏi cho lớp " + grade + " là gì?";
            q.questionEn = "What is this sample question for grade " + grade + "?";
            q.options = new String[]{
                "Đáp án A / Answer A",
                "Đáp án B / Answer B",
                "Đáp án C / Answer C",
                "Đáp án D / Answer D"
            };
            q.correctIndex = 0;
            q.explanation = "Dữ liệu mẫu / Sample explanation";
            list.add(q);
        }
        return list;
    }

    public List<Question> getSampleQuestions(int grade) {
        return getQuestionsByGrade(grade);
    }

    public long saveUserAnswer(int questionId, int selectedIndex, boolean isCorrect) {
        return dbHelper.saveUserAnswer(questionId, selectedIndex, isCorrect);
    }

    public int getTotalQuestionCount() {
        importQuestionsFromAssetsIfNeeded();
        return dbHelper.getTotalQuestionCount();
    }
}
