
package com.vietanh.bilingualquiz.data;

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

    private ActiveExamSession(TestConfig config, List<Question> questions) {
        this.config = config;
        this.questions = questions;
        this.selectedAnswers = new int[questions.size()];
        Arrays.fill(this.selectedAnswers, -1);
        this.flagged = new boolean[questions.size()];
        this.endTimeMillis = android.os.SystemClock.elapsedRealtime() + config.durationMinutes * 60_000L;
    }

    public static synchronized ActiveExamSession getOrCreate(
            Context context, TestConfig config, List<Question> questions) {
        if (instance == null || instance.isSubmitted) {
            instance = new ActiveExamSession(config, questions);
            instance.scheduleBackgroundAutoSubmit(context.getApplicationContext());
        }
        return instance;
    }

    public static synchronized ActiveExamSession getCurrent() {
        return instance;
    }

    public static synchronized void clear() {
        if (instance != null) {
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
                sql.setTransactionSuccessful();
            } finally {
                sql.endTransaction();
            }
        }
    }
}
