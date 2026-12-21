
package com.vietanh.bilingualquiz.data;

import android.provider.Settings;
import org.json.*;
import java.util.ArrayList;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.model.ExamAnswer;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.model.TestConfig;

import java.util.Arrays;
import java.util.List;

/**
 * Giữ trạng thái bài thi đang diễn ra qua các lần xoay màn hình
 * và tự động nộp bài đúng hạn ngay cả khi app đang ở nền.
 */
public class ActiveExamSession {
    private static ActiveExamSession instance;

    public final TestConfig config;
    public final List<Question> questions;
    public final int[] selectedAnswers;
    public final boolean[] flagged;
    public int currentIndex = 0;

    private final long endTimeMillis;
    public boolean isSubmitted = false;
    public boolean autoSubmitted = false;
    public long savedAttemptId = -1;
    public ExamEngine.ExamResult savedResult;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable autoSubmitRunnable;

    private static final String DRAFT = "active_exam_v1";
    private final Context app;

    private static int boot(Context context) {
        return Settings.Global.getInt(context.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
    }

    public synchronized void saveDraft() {
        if (isSubmitted) return;
        try (QuizDbHelper helper = new QuizDbHelper(app)) {
            JSONArray items = new JSONArray();
            for (int i = 0; i < questions.size(); i++) {
                Question q = questions.get(i);
                items.put(new JSONObject().put("id", q.id).put("subject", q.subject)
                        .put("vi", q.questionVi).put("en", q.questionEn)
                        .put("a", new JSONArray(q.optionsVi)).put("b", new JSONArray(q.optionsEn))
                        .put("correct", q.correctIndex).put("level", q.difficulty)
                        .put("exVi", q.explanationVi).put("exEn", q.explanationEn)
                        .put("answer", selectedAnswers[i]).put("flag", flagged[i]));
            }
            JSONObject draft = new JSONObject().put("grade", config.grade)
                    .put("duration", config.durationMinutes).put("difficulty", config.difficulty)
                    .put("index", currentIndex).put("items", items)
                    .put("boot", boot(app)).put("deadline", endTimeMillis)
                    .put("wall", System.currentTimeMillis() + remainingMillis());
            helper.getWritableDatabase().execSQL("INSERT OR REPLACE INTO db_meta (key,value) VALUES (?,?)",
                    new Object[]{DRAFT, draft.toString()});
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String[] options(JSONArray a) throws JSONException {
        String[] values = new String[Question.OPTION_COUNT];
        for (int i = 0; i < values.length; i++) values[i] = a.getString(i);
        return values;
    }

    public static synchronized ActiveExamSession restore(Context context) {
        if (instance != null) return instance;
        try (QuizDbHelper helper = new QuizDbHelper(context)) {
            String raw = helper.getMeta(DRAFT);
            if (raw == null || raw.isEmpty()) return null;
            try {
                JSONObject draft = new JSONObject(raw);
                JSONArray items = draft.getJSONArray("items");
                int index = draft.getInt("index");
                if (index < 0 || index >= items.length()) throw new JSONException("Invalid index");
                TestConfig cfg = new TestConfig(draft.getInt("grade"), items.length(),
                        draft.getInt("duration"), draft.getString("difficulty"));
                List<Question> list = new ArrayList<>();
                for (int i = 0; i < items.length(); i++) {
                    JSONObject q = items.getJSONObject(i);
                    int correct = q.getInt("correct");
                    int answer = q.getInt("answer");
                    if (correct < 0 || correct >= Question.OPTION_COUNT ||
                            answer < -1 || answer >= Question.OPTION_COUNT) throw new JSONException("Invalid option");
                    list.add(new Question(q.getInt("id"), cfg.grade, q.optString("subject"),
                            q.getString("vi"), q.getString("en"), options(q.getJSONArray("a")),
                            options(q.getJSONArray("b")), correct, q.optString("exVi"),
                            q.optString("exEn"), q.getString("level"), false));
                }
                // elapsedRealtime resets on reboot. Only then use the calendar deadline.
                int boot = boot(context);
                long now = android.os.SystemClock.elapsedRealtime();
                long deadline = boot >= 0 && draft.getInt("boot") == boot ? draft.getLong("deadline")
                        : now + Math.min(cfg.durationMinutes * 60_000L,
                                Math.max(0L, draft.getLong("wall") - System.currentTimeMillis()));
                ActiveExamSession restored = new ActiveExamSession(context, cfg, list, deadline);
                restored.currentIndex = index;
                for (int i = 0; i < items.length(); i++) {
                    restored.selectedAnswers[i] = items.getJSONObject(i).getInt("answer");
                    restored.flagged[i] = items.getJSONObject(i).getBoolean("flag");
                }
                instance = restored;
                restored.scheduleBackgroundAutoSubmit(restored.app);
                return restored;
            } catch (JSONException invalid) {
                helper.getWritableDatabase().delete("db_meta", "key=?", new String[]{DRAFT});
                return null;
            }
        }
    }

    private ActiveExamSession(Context context, TestConfig config, List<Question> questions, long deadline) {
        app = context.getApplicationContext();
        this.config = config;
        this.questions = questions;
        this.selectedAnswers = new int[questions.size()];
        Arrays.fill(this.selectedAnswers, -1);
        this.flagged = new boolean[questions.size()];
        this.endTimeMillis = deadline;
    }

    public static synchronized ActiveExamSession getOrCreate(
            Context context, TestConfig config, List<Question> questions) {
        if (instance == null || instance.isSubmitted) {
            instance = new ActiveExamSession(context, config, questions,
                    android.os.SystemClock.elapsedRealtime() + config.durationMinutes * 60_000L);
            instance.scheduleBackgroundAutoSubmit(context.getApplicationContext());
        }
        return instance;
    }

    public static synchronized ActiveExamSession getCurrent() {
        return instance;
    }

    public static synchronized void clear() {
        if (instance != null) {
            if (!instance.isSubmitted) {
                try (QuizDbHelper helper = new QuizDbHelper(instance.app)) {
                    helper.getWritableDatabase().delete("db_meta", "key=?", new String[]{DRAFT});
                }
            }
            instance.cancelTimer();
            instance = null;
        }
    }

    private void scheduleBackgroundAutoSubmit(final Context appContext) {
        cancelTimer();
        long delay = remainingMillis();
        autoSubmitRunnable = () -> submit(appContext, true);
        handler.postDelayed(autoSubmitRunnable, delay);
    }

    public void cancelTimer() {
        if (autoSubmitRunnable != null) {
            handler.removeCallbacks(autoSubmitRunnable);
            autoSubmitRunnable = null;
        }
    }

    public long remainingMillis() {
        return Math.max(0L, endTimeMillis - android.os.SystemClock.elapsedRealtime());
    }

    public synchronized void submit(Context context, boolean isAuto) {
        if (isSubmitted) return;
        isSubmitted = true;
        autoSubmitted = isAuto || remainingMillis() == 0;
        cancelTimer();

        Context appCtx = context.getApplicationContext();
        boolean vi = LanguageSettings.isVietnamese(appCtx);
        savedResult = ExamEngine.gradeExam(questions, selectedAnswers, vi);

        try (QuizDbHelper db = new QuizDbHelper(appCtx)) {
            android.database.sqlite.SQLiteDatabase sql = db.getWritableDatabase();
            sql.beginTransaction();
            try {
                savedAttemptId = db.saveExamAttempt(config.grade, savedResult.correctCount, savedResult.total);
                WrongQuestionRepository wrong = new WrongQuestionRepository(db);
                for (int i = 0; i < savedResult.answers.size(); i++) {
                    ExamAnswer ans = savedResult.answers.get(i);
                    db.saveExamAnswer(savedAttemptId, ans);
                    if (!ans.isCorrect) wrong.saveWrongQuestion(questions.get(i));
                }
                sql.delete("db_meta", "key=?", new String[]{DRAFT});
                sql.setTransactionSuccessful();
            } finally {
                sql.endTransaction();
            }
        }
    }
}
