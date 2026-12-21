package com.vietanh.bilingualquiz.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import com.vietanh.bilingualquiz.LanguageSettings;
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

    private final Context context;
    private final QuizDbHelper dbHelper;

    public QuestionRepository(Context context) {
        this(context, (String) null);
    }

    public QuestionRepository(Context context, String databaseName) {
        this.context = context.getApplicationContext();
        this.dbHelper = new QuizDbHelper(this.context, databaseName);
        seedAssetsIfNeeded();
        syncDifficultyIfNeeded();
    }

    public QuestionRepository(Context context, QuizDbHelper dbHelper) {
        this.context = context.getApplicationContext();
        this.dbHelper = dbHelper;
        seedAssetsIfNeeded();
        syncDifficultyIfNeeded();
    }

    private JSONArray readAssetQuestions() throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                context.getAssets().open("questions_sample.json"), StandardCharsets.UTF_8))) {
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) text.append(line);
            return new JSONObject(text.toString()).getJSONArray("questions");
        }
    }

    public void seedAssetsIfNeeded() {
        if ("2".equals(dbHelper.getMeta("question_bank_version"))) return;
        try {
            JSONArray questions = readAssetQuestions();
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();
            try {
                boolean fresh = !"1".equals(dbHelper.getMeta("assets_seeded"))
                        && dbHelper.getAllQuestionRowCount() == 0;
                for (int i = 0; i < questions.length(); i++) {
                    JSONObject item = questions.getJSONObject(i);
                    ContentValues values = parseQuestionObjectToValues(item);
                    if (values == null) throw new org.json.JSONException("Invalid asset #" + i);
                    values.put("difficulty_customized", 0);
                    if (fresh) {
                        db.insertOrThrow("questions", null, values);
                    } else {
                        // Match only the original generated prompts. Deleted IDs stay deleted.
                        int id = item.getInt("id");
                        int grade = item.getInt("grade");
                        int number = id - (grade - 1) * 25;
                        values.remove("is_hidden");
                        db.update("questions", values,
                                "id=? AND grade=? AND COALESCE(difficulty_customized,0)=0 "
                                + "AND question_vi=(? || subject || ?) AND question_en=(? || subject || ?)",
                                new String[]{String.valueOf(id), String.valueOf(grade),
                                        "Câu hỏi lập trình số " + number + " về ",
                                        " dành cho học sinh lớp " + grade + "?",
                                        "Programming question number " + number + " about ",
                                        " for grade " + grade + "?"});
                    }
                }
                QuizDbHelper.setMeta(db, "assets_seeded", "1");
                QuizDbHelper.setMeta(db, "question_bank_version", "2");
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (Exception e) {
            Log.e(TAG, "Cannot install question bank", e);
        }
    }

    private void syncDifficultyIfNeeded() {
        if (!"1".equals(dbHelper.getMeta("difficulty_synced_v3")) && dbHelper.getAllQuestionRowCount() > 0) {
            SQLiteDatabase db = dbHelper.getWritableDatabase();

            // Sync difficulty from JSON for existing rows only (NO INSERTS)
            try {
                JSONArray jsonArray = readAssetQuestions();
                boolean jsonHasEasy = false;
                boolean jsonHasHard = false;
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    String diff = Question.normalizeDifficulty(obj.optString("difficulty", "medium"));
                    if ("easy".equals(diff)) jsonHasEasy = true;
                    if ("hard".equals(diff)) jsonHasHard = true;
                }

                if (!jsonHasEasy || !jsonHasHard) {
                    return; // Do not set flag if JSON lacks easy or hard questions
                }

                db.beginTransaction();
                try {
                    // Old v9 did not track edits. Preserve ambiguous medium values in a
                    // mixed bank, but still repair an all-medium bank or a single edit.
                    boolean mixed;
                    try (Cursor c = db.rawQuery("SELECT COUNT(DISTINCT LOWER(TRIM(difficulty))) "
                            + "FROM questions WHERE difficulty_customized IS NULL "
                            + "AND LOWER(TRIM(difficulty)) IN ('easy','hard')", null)) {
                        mixed = c.moveToFirst() && c.getInt(0) == 2;
                    }
                    String eligible = "id = ? AND COALESCE(difficulty_customized, 0) = 0 AND ("
                            + "difficulty IS NULL OR TRIM(difficulty) = ''"
                            + (mixed ? "" : " OR LOWER(TRIM(difficulty)) = 'medium'") + ")";
                    for (int i = 0; i < jsonArray.length(); i++) {
                        JSONObject obj = jsonArray.getJSONObject(i);
                        int id = obj.optInt("id", -1);
                        String diff = Question.normalizeDifficulty(obj.optString("difficulty", "medium"));
                        if (id > 0) {
                            ContentValues cv = new ContentValues();
                            cv.put("difficulty", diff);
                            db.update("questions", cv, eligible, new String[]{String.valueOf(id)});
                        }
                    }
                    dbHelper.setMeta("difficulty_synced_v3", "1");
                    dbHelper.setMeta("difficulty_synced_v2", "1");
                    dbHelper.setMeta("difficulty_synced", "1");
                    db.setTransactionSuccessful();
                } finally {
                    db.endTransaction();
                }
            } catch (Exception e) {
                Log.e(TAG, "Error syncing difficulty from assets", e);
            }
        }
    }

    public List<Question> getQuestionsByGrade(int grade) {
        List<Question> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query("questions", null, "grade = ? AND COALESCE(is_hidden, 0) = 0",
                new String[]{String.valueOf(grade)}, null, null, "id ASC")) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public List<Question> getQuestionsByGradeAndDifficulty(int grade, String difficulty) {
        if (difficulty == null || difficulty.trim().isEmpty()) {
            return getQuestionsByGrade(grade);
        }
        String lower = difficulty.trim().toLowerCase();
        if (lower.equals("all") || lower.equals("tất cả") || lower.equals("tat ca") || lower.equals("tat_ca")) {
            return getQuestionsByGrade(grade);
        }

        List<Question> list = new ArrayList<>();
        String normDiff = Question.normalizeDifficulty(difficulty);
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query("questions", null, "grade = ? AND difficulty = ? AND COALESCE(is_hidden, 0) = 0",
                new String[]{String.valueOf(grade), normDiff}, null, null, "id ASC")) {
            while (cursor.moveToNext()) {
                list.add(cursorToQuestion(cursor));
            }
        }
        return list;
    }

    public List<Question> getQuestionsForExam(int grade) {
        return getQuestionsByGrade(grade);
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
        boolean vi = LanguageSettings.isVietnamese(context);
        Set<Integer> existingIds = getAllQuestionIds();
        JsonQuestionValidator.ValidationResult validationResult = JsonQuestionValidator.validate(jsonContent, existingIds, vi);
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
                    if (values == null) {
                        throw new org.json.JSONException("Invalid question #" + (i + 1));
                    }
                    values.put("difficulty_customized", 1);
                    long res = db.insertWithOnConflict("questions", null, values, SQLiteDatabase.CONFLICT_FAIL);
                    if (res == -1) {
                        int qId = obj.optInt("id", i + 1);
                        List<String> errs = new ArrayList<>();
                        errs.add(vi ? "Trùng ID: câu hỏi có ID " + qId + " đã tồn tại trong cơ sở dữ liệu."
                                : "Duplicate ID: question with ID " + qId + " already exists in database.");
                        return new JsonQuestionValidator.ValidationResult(false, errs);
                    }
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            return new JsonQuestionValidator.ValidationResult(true, new ArrayList<>());
        } catch (Exception e) {
            List<String> errs = new ArrayList<>();
            errs.add((vi ? "Lỗi nhập JSON: " : "Import error: ") + e.getMessage());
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
                obj.put("subject", q.subject != null ? q.subject : "");
                obj.put("questionVi", q.questionVi != null ? q.questionVi : "");
                obj.put("questionEn", q.questionEn != null ? q.questionEn : "");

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
                obj.put("difficulty", q.difficulty != null ? q.difficulty : "medium");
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

            String qVi = JsonQuestionValidator.getField(obj, "questionVi", "question_vi");
            String qEn = JsonQuestionValidator.getField(obj, "questionEn", "question_en");
            if (qVi.isEmpty() && qEn.isEmpty()) {
                String qSingle = JsonQuestionValidator.getField(obj, "question");
                String[] split = JsonQuestionValidator.splitLegacyBilingual(qSingle);
                qVi = split[0];
                qEn = split[1];
            }
            if (qVi.isEmpty()) qVi = qEn;
            if (qEn.isEmpty()) qEn = qVi;

            String[] optionsVi = new String[Question.OPTION_COUNT];
            String[] optionsEn = new String[Question.OPTION_COUNT];

            JSONArray optViArr = JsonQuestionValidator.getJsonArray(obj, "optionsVi", "options_vi");
            JSONArray optEnArr = JsonQuestionValidator.getJsonArray(obj, "optionsEn", "options_en");
            JSONArray optArr = JsonQuestionValidator.getJsonArray(obj, "options");

            if (optViArr != null && optEnArr != null) {
                for (int j = 0; j < Question.OPTION_COUNT; j++) {
                    optionsVi[j] = !optViArr.isNull(j) ? optViArr.optString(j, "") : "";
                    optionsEn[j] = !optEnArr.isNull(j) ? optEnArr.optString(j, "") : "";
                }
            } else if (optArr != null) {
                for (int j = 0; j < Math.min(optArr.length(), Question.OPTION_COUNT); j++) {
                    String opt = !optArr.isNull(j) ? optArr.optString(j, "") : "";
                    String[] split = JsonQuestionValidator.splitLegacyBilingual(opt);
                    optionsVi[j] = split[0];
                    optionsEn[j] = split[1];
                }
            }

            int correctIndex = obj.has("correctIndex") ? obj.optInt("correctIndex", 0) : obj.optInt("correct_index", 0);

            String expVi = JsonQuestionValidator.getField(obj, "explanationVi", "explanation_vi");
            String expEn = JsonQuestionValidator.getField(obj, "explanationEn", "explanation_en");
            String expSingle = JsonQuestionValidator.getField(obj, "explanation");

            if (expVi.isEmpty() && expEn.isEmpty() && !expSingle.isEmpty()) {
                String[] expSplit = JsonQuestionValidator.splitLegacyBilingual(expSingle);
                expVi = expSplit[0];
                expEn = expSplit[1];
            }

            String diff = Question.normalizeDifficulty(obj.optString("difficulty", "medium"));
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
            values.put("difficulty", diff);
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

        int idIdx = cursor.getColumnIndex("id");
        q.id = (idIdx != -1 && !cursor.isNull(idIdx)) ? cursor.getInt(idIdx) : 0;

        int gradeIdx = cursor.getColumnIndex("grade");
        q.grade = (gradeIdx != -1 && !cursor.isNull(gradeIdx)) ? cursor.getInt(gradeIdx) : 8;

        int subjIdx = cursor.getColumnIndex("subject");
        q.subject = (subjIdx != -1 && !cursor.isNull(subjIdx)) ? cursor.getString(subjIdx) : "";

        int qViIdx = cursor.getColumnIndex("question_vi");
        q.questionVi = (qViIdx != -1 && !cursor.isNull(qViIdx)) ? cursor.getString(qViIdx) : "";

        int qEnIdx = cursor.getColumnIndex("question_en");
        q.questionEn = (qEnIdx != -1 && !cursor.isNull(qEnIdx)) ? cursor.getString(qEnIdx) : q.questionVi;

        q.optionsVi = new String[Question.OPTION_COUNT];
        q.optionsEn = new String[Question.OPTION_COUNT];
        for (int j = 0; j < Question.OPTION_COUNT; j++) {
            int optViIdx = cursor.getColumnIndex("option_vi_" + j);
            int optEnIdx = cursor.getColumnIndex("option_en_" + j);

            q.optionsVi[j] = (optViIdx != -1 && !cursor.isNull(optViIdx)) ? cursor.getString(optViIdx) : "";
            q.optionsEn[j] = (optEnIdx != -1 && !cursor.isNull(optEnIdx)) ? cursor.getString(optEnIdx) : q.optionsVi[j];
        }

        int ciIdx = cursor.getColumnIndex("correct_index");
        q.correctIndex = (ciIdx != -1 && !cursor.isNull(ciIdx)) ? cursor.getInt(ciIdx) : 0;

        int expViIdx = cursor.getColumnIndex("explanation_vi");
        q.explanationVi = (expViIdx != -1 && !cursor.isNull(expViIdx)) ? cursor.getString(expViIdx) : "";

        int expEnIdx = cursor.getColumnIndex("explanation_en");
        q.explanationEn = (expEnIdx != -1 && !cursor.isNull(expEnIdx)) ? cursor.getString(expEnIdx) : q.explanationVi;

        int diffIdx = cursor.getColumnIndex("difficulty");
        String diffStr = (diffIdx != -1 && !cursor.isNull(diffIdx)) ? cursor.getString(diffIdx) : "medium";
        q.difficulty = Question.normalizeDifficulty(diffStr);

        int hidIdx = cursor.getColumnIndex("is_hidden");
        q.isHidden = (hidIdx != -1 && !cursor.isNull(hidIdx)) && cursor.getInt(hidIdx) == 1;

        return q;
    }

    private ContentValues questionToContentValues(Question q) {
        ContentValues values = new ContentValues();
        values.put("id", q.id);
        values.put("grade", q.grade);
        values.put("subject", q.subject != null ? q.subject : "");
        values.put("question_vi", q.questionVi != null ? q.questionVi : "");
        values.put("question_en", q.questionEn != null ? q.questionEn : "");
        for (int i = 0; i < Question.OPTION_COUNT; i++) {
            String oVi = (q.optionsVi != null && i < q.optionsVi.length && q.optionsVi[i] != null) ? q.optionsVi[i] : "";
            String oEn = (q.optionsEn != null && i < q.optionsEn.length && q.optionsEn[i] != null) ? q.optionsEn[i] : oVi;
            values.put("option_vi_" + i, oVi);
            values.put("option_en_" + i, oEn);
        }
        values.put("correct_index", q.correctIndex);
        values.put("explanation_vi", q.explanationVi != null ? q.explanationVi : "");
        values.put("explanation_en", q.explanationEn != null ? q.explanationEn : "");
        values.put("difficulty", Question.normalizeDifficulty(q.difficulty));
        values.put("difficulty_customized", 1);
        values.put("is_hidden", q.isHidden ? 1 : 0);
        return values;
    }

    public List<Question> getSampleQuestions(int grade) {
        return getQuestionsByGrade(grade);
    }

    public long saveUserAnswer(int questionId, int selectedIndex, boolean isCorrect) {
        return dbHelper.saveUserAnswer(questionId, selectedIndex, isCorrect);
    }

    public int getTotalQuestionCount() {
        return dbHelper.getTotalQuestionCount();
    }
}
