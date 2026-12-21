package com.vietanh.bilingualquiz.data;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;

/** Runs against the instrumentation package's private database, never the learner's. */
public final class StatisticsCheck extends Instrumentation {
    private String phase;

    @Override public void onCreate(Bundle args) {
        super.onCreate(args);
        phase = args.getString("phase", "seed");
        start();
    }

    private void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            Context context = getContext();
            check(!context.getPackageName().equals("com.vietanh.bilingualquiz"), "isolated storage");
            StatisticsRepository stats = new StatisticsRepository(context);
            if (phase.equals("seed")) {
                context.deleteDatabase("bilingual_quiz.db");
                check(stats.getSummary(0).total == 0, "empty");
                try (QuizDbHelper db = new QuizDbHelper(context);
                     WrongQuestionRepository wrong = new WrongQuestionRepository(db)) {
                    db.savePracticeAttempt(1, 1, 2);
                    db.saveExamAttempt(1, 4, 5);
                    db.saveAttempt(12, 1, 1);
                    wrong.saveWrongQuestion(7, 1, "A", "A", "B");
                    wrong.saveWrongQuestion(7, 1, "A", "A", "B");
                    wrong.saveWrongQuestion(7, 12, "C", "C", "D");
                    wrong.recordRetry(7, 1, false);
                }
            }
            StatisticsRepository.Summary all = stats.getSummary(0);
            check(all.correct == 6 && all.total == 8 && all.accuracy == 75, "6/8");
            check(Math.abs(all.average - 23.0 / 3) < 0.00001 && all.highest == 10, "average and best");
            check(all.practice == 1 && all.exams == 1 && all.legacy == 1, "types");
            StatisticsRepository.Summary one = stats.getSummary(1);
            check(one.average == 6.5 && one.highest == 8 && one.total - one.correct == 2, "grade 1");
            check(Math.abs(one.accuracy - 500.0 / 7) < 0.00001, "weighted accuracy");
            check(stats.getSummary(9).total == 0 && stats.getSummary(12).correct == 1, "filters");
            check(stats.questionsByGrade()[0] == 7 && stats.attemptsByGrade()[11] == 1, "charts");
            boolean cleared = phase.equals("verify");
            try (WrongQuestionRepository wrong = new WrongQuestionRepository(context);
                 Cursor saved = wrong.getWrongQuestions(1)) {
                check(saved.getCount() == (cleared ? 0 : 1), "persisted retry");
                check(all.pendingWrong == (cleared ? 1 : 2), "dedup by grade");
                if (phase.equals("retry")) wrong.recordRetry(7, 1, true);
            }
            check(stats.getSummary(12).pendingWrong == 1, "other grade intact");
            if (phase.equals("verify")) {
                java.util.List<com.vietanh.bilingualquiz.model.Question> pool =
                        new QuestionRepository(context).getQuestionsByGrade(1);
                ActiveExamSession expired = ActiveExamSession.getOrCreate(context,
                        new com.vietanh.bilingualquiz.model.TestConfig(1, 3, 0, "all"),
                        ExamEngine.generateExam(pool, 3));
                try {
                    waitForIdleSync();
                    check(expired.isSubmitted && expired.autoSubmitted, "deadline auto-submit");
                    check(expired.savedResult.unansweredCount == 3, "all skipped");
                    expired.submit(context, false);
                    check(stats.getSummary(1).exams == one.exams + 1, "single submission");
                } finally {
                    ActiveExamSession.clear();
                }
            }
            result.putString("status", "PASS " + phase);
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            result.putString("error", android.util.Log.getStackTraceString(error));
            finish(Activity.RESULT_CANCELED, result);
        }
    }
}
