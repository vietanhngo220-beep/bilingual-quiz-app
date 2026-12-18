package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class QuestionRepository {
    private static final String TAG = "QuestionRepository";
    private static final String PREF_NAME = "quiz_prefs";
    private static final String SEEDED_KEY = "assets_seeded_v8";

    private final Context context;
    private final QuizDbHelper dbHelper;

    public QuestionRepository(Context context) {
        this.context = context.getApplicationContext();
        this.dbHelper = new QuizDbHelper(this.context);
        seedAssetsIfNeeded();
    }

    public void importQuestionsFromAssetsIfNeeded() {
        seedAssetsIfNeeded();
    }

    public void seedAssetsIfNeeded() {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        int totalCount = dbHelper.getTotalQuestionCount();
        boolean seeded = prefs.getBoolean(SEEDED_KEY, false);

        // Kiểm tra nếu máy nâng cấp từ bản cũ: đã có câu hỏi nhưng chưa có câu easy/hard nào
        boolean needsDifficultySync = false;
        if (totalCount > 0) {
            try (Cursor c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT COUNT(*) FROM questions WHERE difficulty IN ('easy', 'hard')", null)) {
                if (c.moveToFirst() && c.getInt(0) == 0) {
                    needsDifficultySync = true;
                }
            } catch (Exception ignored) {}
        }

        if (totalCount > 0 && !needsDifficultySync) {
            if (!seeded) {
                prefs.edit().putBoolean(SEEDED_KEY, true).apply();
            }
            return;
        }

        if (!seeded || needsDifficultySync) {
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

                JSONObject jsonObject = new JSONObject(sb.toString());
                JSONArray jsonArray = jsonObject.getJSONArray("questions");

                SQLiteDatabase db = dbHelper.getWritableDatabase();
                db.beginTransaction();
                try {
                    for (int i = 0; i < jsonArray.length(); i++) {
                        JSONObject obj = jsonArray.getJSONObject(i);
                        ContentValues values = parseQuestionObjectToValues(obj);
                        if (values != null) {
                            long inserted = db.insertWithOnConflict("questions", null, values, SQLiteDatabase.CONFLICT_IGNORE);
                            if (inserted == -1 && needsDifficultySync) {
                                ContentValues diffVal = new ContentValues();
                                diffVal.put("difficulty", values.getAsString("difficulty"));
                                db.update("questions", diffVal, "id = ?", new String[]{String.valueOf(values.getAsInteger("id"))});
                            }
                        }
                    }
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }

                prefs.edit().putBoolean(SEEDED_KEY, true).apply();
            } catch (Exception e) {
                Log.e(TAG, "Error seeding questions from assets", e);
            }
        }
    }

    public List<Question> getQuestionsByGrade(int grade) {
        List<Question> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query("questions", null, "grade = ? AND is_hidden = 0",
                new String[]{String.valueOf(grade)}, null, null, null)) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public List<Question> getQuestionsByGradeAndDifficulty(int grade, String difficulty) {
        List<Question> allByGrade = getQuestionsByGrade(grade);
        if (difficulty == null || difficulty.equalsIgnoreCase("all")) {
            return allByGrade;
        }
        String target = Question.normalizeDifficulty(difficulty);
        List<Question> filtered = new ArrayList<>();
        for (Question q : allByGrade) {
            if (target.equals(Question.normalizeDifficulty(q.difficulty))) {
                filtered.add(q);
            }
        }
        return filtered;
    }

    // --- Admin Methods ---

    public List<Question> getAllQuestions(int gradeFilter) {
        List<Question> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = gradeFilter > 0 ? "grade = ?" : null;
        String[] selectionArgs = gradeFilter > 0 ? new String[]{String.valueOf(gradeFilter)} : null;

        try (Cursor cursor = db.query("questions", null, selection, selectionArgs, null, null, "grade ASC, id ASC")) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public List<Question> searchQuestions(String query, int gradeFilter) {
        List<Question> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        StringBuilder selection = new StringBuilder("1=1");
        List<String> argsList = new ArrayList<>();

        if (gradeFilter > 0) {
            selection.append(" AND grade = ?");
            argsList.add(String.valueOf(gradeFilter));
        }

        if (query != null && !query.trim().isEmpty()) {
            selection.append(" AND (CAST(id AS TEXT) LIKE ? OR question_vi LIKE ? OR question_en LIKE ? OR subject LIKE ?)");
            String qLike = "%" + query.trim() + "%";
            argsList.add(qLike);
            argsList.add(qLike);
            argsList.add(qLike);
            argsList.add(qLike);
        }

        try (Cursor cursor = db.query("questions", null, selection.toString(), argsList.toArray(new String[0]), null, null, "grade ASC, id ASC")) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public boolean insertQuestion(Question q) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = questionToContentValues(q);
        long result = db.insertWithOnConflict("questions", null, values, SQLiteDatabase.CONFLICT_FAIL);
        return result != -1;
    }

    public boolean updateQuestion(Question q) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = questionToContentValues(q);
        int rows = db.update("questions", values, "id = ?", new String[]{String.valueOf(q.id)});
        return rows > 0;
    }

    public boolean setQuestionHidden(int id, boolean hidden) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("is_hidden", hidden ? 1 : 0);
        int rows = db.update("questions", values, "id = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteQuestion(int id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete("questions", "id = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public int getNextAvailableId() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT COALESCE(MAX(id), 0) + 1 FROM questions", null)) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 1;
    }

    public JsonQuestionValidator.ValidationResult importQuestionsFromJson(String jsonContent) {
        Set<Integer> existingIds = getAllQuestionIds();
        JsonQuestionValidator.ValidationResult validationResult = JsonQuestionValidator.validate(jsonContent, existingIds);
        if (!validationResult.isValid) {
            return validationResult;
        }

        try {
            JSONObject root = new JSONObject(jsonContent);
            JSONArray jsonArray = root.getJSONArray("questions");
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    ContentValues values = parseQuestionObjectToValues(obj);
                    if (values != null) {
                        db.insertWithOnConflict("questions", null, values, SQLiteDatabase.CONFLICT_REPLACE);
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return new JsonQuestionValidator.ValidationResult(true, new ArrayList<>());
        } catch (Exception e) {
            List<String> errs = new ArrayList<>();
            errs.add("Import error: " + e.getMessage());
            return new JsonQuestionValidator.ValidationResult(false, errs);
        }
    }

    public String exportQuestionsToJson() {
        List<Question> allQuestions = getAllQuestions(0);
        try {
            JSONObject root = new JSONObject();
            root.put("version", 1);
            JSONArray jsonArray = new JSONArray();

            for (Question q : allQuestions) {
                JSONObject obj = new JSONObject();
                obj.put("id", q.id);
                obj.put("grade", q.grade);
                obj.put("subject", q.subject);
                obj.put("questionVi", q.questionVi);
                obj.put("questionEn", q.questionEn);

                JSONArray optViArr = new JSONArray();
                JSONArray optEnArr = new JSONArray();
                for (int j = 0; j < Question.OPTION_COUNT; j++) {
                    optViArr.put(q.optionsVi[j] != null ? q.optionsVi[j] : "");
                    optEnArr.put(q.optionsEn[j] != null ? q.optionsEn[j] : "");
                }
                obj.put("optionsVi", optViArr);
                obj.put("optionsEn", optEnArr);

                obj.put("correctIndex", q.correctIndex);
                obj.put("explanationVi", q.explanationVi != null ? q.explanationVi : "");
                obj.put("explanationEn", q.explanationEn != null ? q.explanationEn : "");
                obj.put("difficulty", Question.normalizeDifficulty(q.difficulty));
                obj.put("is_hidden", q.isHidden ? 1 : 0);
                jsonArray.put(obj);
            }
            root.put("questions", jsonArray);
            return root.toString(2);
        } catch (Exception e) {
            Log.e(TAG, "Error exporting questions to JSON", e);
            return "{\"version\":1,\"questions\":[]}";
        }
    }

    private ContentValues parseQuestionObjectToValues(JSONObject obj) {
        try {
            int id = obj.optInt("id", -1);
            int grade = obj.optInt("grade", 8);
            String subject = obj.optString("subject", "General");

            String qVi = getField(obj, "questionVi", "question_vi", "question");
            String qEn = getField(obj, "questionEn", "question_en");
            if (qEn.isEmpty()) qEn = qVi;

            String[] optionsVi = new String[Question.OPTION_COUNT];
            String[] optionsEn = new String[Question.OPTION_COUNT];

            JSONArray optViArr = getJsonArray(obj, "optionsVi", "options_vi");
            JSONArray optEnArr = getJsonArray(obj, "optionsEn", "options_en");
            JSONArray optArr = getJsonArray(obj, "options");

            if (optViArr != null && optEnArr != null) {
                for (int j = 0; j < Question.OPTION_COUNT; j++) {
                    optionsVi[j] = optViArr.optString(j, "");
                    optionsEn[j] = optEnArr.optString(j, "");
                }
            } else if (optArr != null) {
                for (int j = 0; j < Math.min(optArr.length(), Question.OPTION_COUNT); j++) {
                    String[] split = splitLegacyBilingual(optArr.optString(j, ""));
                    optionsVi[j] = split[0];
                    optionsEn[j] = split[1];
                }
            }

            int correctIndex = obj.has("correctIndex") ? obj.optInt("correctIndex", 0) : obj.optInt("correct_index", 0);

            String expVi = getField(obj, "explanationVi", "explanation_vi");
            String expEn = getField(obj, "explanationEn", "explanation_en");
            String expSingle = getField(obj, "explanation");

            if (!expSingle.isEmpty() && expVi.isEmpty() && expEn.isEmpty()) {
                String[] expSplit = splitLegacyBilingual(expSingle);
                expVi = expSplit[0];
                expEn = expSplit[1];
            }
            if (expVi.isEmpty()) expVi = "Giải thích / Explanation";
            if (expEn.isEmpty()) expEn = expVi;

            String difficulty = Question.normalizeDifficulty(obj.optString("difficulty", "medium"));
            int isHidden = obj.optInt("is_hidden", obj.optBoolean("isHidden", false) ? 1 : 0);

            ContentValues values = new ContentValues();
            values.put("id", id);
            values.put("grade", grade);
            values.put("subject", subject);
            values.put("question_vi", qVi);
            values.put("question_en", qEn);
            for (int j = 0; j < Question.OPTION_COUNT; j++) {
                values.put("option_vi_" + j, optionsVi[j] != null ? optionsVi[j] : "");
                values.put("option_en_" + j, optionsEn[j] != null ? optionsEn[j] : "");
            }
            values.put("correct_index", correctIndex);
            values.put("explanation_vi", expVi);
            values.put("explanation_en", expEn);
            values.put("difficulty", difficulty);
            values.put("is_hidden", isHidden);
            return values;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing question object", e);
            return null;
        }
    }

    private Set<Integer> getAllQuestionIds() {
        Set<Integer> ids = new HashSet<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT id FROM questions", null)) {
            while (cursor.moveToNext()) {
                ids.add(cursor.getInt(0));
            }
        }
        return ids;
    }

    private Question cursorToQuestion(Cursor cursor) {
        Question q = new Question();
        q.id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
        q.grade = cursor.getInt(cursor.getColumnIndexOrThrow("grade"));
        q.subject = cursor.getString(cursor.getColumnIndexOrThrow("subject"));
        q.questionVi = cursor.getString(cursor.getColumnIndexOrThrow("question_vi"));
        q.questionEn = cursor.getString(cursor.getColumnIndexOrThrow("question_en"));

        q.optionsVi = new String[Question.OPTION_COUNT];
        q.optionsEn = new String[Question.OPTION_COUNT];
        for (int j = 0; j < Question.OPTION_COUNT; j++) {
            try {
                q.optionsVi[j] = cursor.getString(cursor.getColumnIndexOrThrow("option_vi_" + j));
                q.optionsEn[j] = cursor.getString(cursor.getColumnIndexOrThrow("option_en_" + j));
            } catch (Exception e) {
                try {
                    String legacyOpt = cursor.getString(cursor.getColumnIndexOrThrow("option_" + j));
                    String[] split = splitLegacyBilingual(legacyOpt);
                    q.optionsVi[j] = split[0];
                    q.optionsEn[j] = split[1];
                } catch (Exception ignored) {
                    q.optionsVi[j] = "";
                    q.optionsEn[j] = "";
                }
            }
        }
        q.correctIndex = cursor.getInt(cursor.getColumnIndexOrThrow("correct_index"));

        try {
            q.explanationVi = cursor.getString(cursor.getColumnIndexOrThrow("explanation_vi"));
            q.explanationEn = cursor.getString(cursor.getColumnIndexOrThrow("explanation_en"));
        } catch (Exception e) {
            try {
                String legacyExp = cursor.getString(cursor.getColumnIndexOrThrow("explanation"));
                String[] split = splitLegacyBilingual(legacyExp);
                q.explanationVi = split[0];
                q.explanationEn = split[1];
            } catch (Exception ignored) {
                q.explanationVi = "";
                q.explanationEn = "";
            }
        }

        int diffIdx = cursor.getColumnIndex("difficulty");
        q.difficulty = diffIdx >= 0 ? Question.normalizeDifficulty(cursor.getString(diffIdx)) : "medium";
        q.isHidden = cursor.getInt(cursor.getColumnIndexOrThrow("is_hidden")) == 1;
        return q;
    }

    private ContentValues questionToContentValues(Question q) {
        ContentValues values = new ContentValues();
        values.put("id", q.id);
        values.put("grade", q.grade);
        values.put("subject", q.subject);
        values.put("question_vi", q.questionVi);
        values.put("question_en", q.questionEn);
        if (q.optionsVi != null) {
            for (int i = 0; i < Math.min(q.optionsVi.length, Question.OPTION_COUNT); i++) {
                values.put("option_vi_" + i, q.optionsVi[i] != null ? q.optionsVi[i] : "");
            }
        }
        if (q.optionsEn != null) {
            for (int i = 0; i < Math.min(q.optionsEn.length, Question.OPTION_COUNT); i++) {
                values.put("option_en_" + i, q.optionsEn[i] != null ? q.optionsEn[i] : "");
            }
        }
        values.put("correct_index", q.correctIndex);
        values.put("explanation_vi", q.explanationVi != null ? q.explanationVi : "");
        values.put("explanation_en", q.explanationEn != null ? q.explanationEn : "");
        values.put("difficulty", Question.normalizeDifficulty(q.difficulty));
        values.put("is_hidden", q.isHidden ? 1 : 0);
        return values;
    }

    private static String getField(JSONObject obj, String... keys) {
        if (obj == null || keys == null) return "";
        for (String key : keys) {
            if (obj.has(key) && !obj.isNull(key)) {
                String val = obj.optString(key, "").trim();
                if (!val.isEmpty()) return val;
            }
        }
        return "";
    }

    private static JSONArray getJsonArray(JSONObject obj, String... keys) {
        if (obj == null || keys == null) return null;
        for (String key : keys) {
            JSONArray arr = obj.optJSONArray(key);
            if (arr != null) return arr;
        }
        return null;
    }

    private static String[] splitLegacyBilingual(String raw) {
        if (raw == null) return new String[]{"", ""};
        String[] parts = raw.split("\\s*/\\s*", 2);
        if (parts.length < 2) {
            String trimmed = raw.trim();
            return new String[]{trimmed, trimmed};
        }
        return new String[]{parts[0].trim(), parts[1].trim()};
    }

    public List<Question> getSampleQuestions(int grade) {
        return getQuestionsByGrade(grade);
    }

    public List<Question> getQuestionsForExam(int grade) {
        return getQuestionsByGrade(grade);
    }

    public long saveUserAnswer(int questionId, int selectedIndex, boolean isCorrect) {
        return dbHelper.saveUserAnswer(questionId, selectedIndex, isCorrect);
    }

    public int getTotalQuestionCount() {
        return dbHelper.getTotalQuestionCount();
    }
}