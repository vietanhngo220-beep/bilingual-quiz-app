package com.vietanh.bilingualquiz;

import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.data.QuizDbHelper;
import com.vietanh.bilingualquiz.model.ExamAnswer;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.ui.QuizActivity;

import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.hamcrest.TypeSafeMatcher;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static org.hamcrest.CoreMatchers.allOf;
import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.CoreMatchers.instanceOf;

@RunWith(AndroidJUnit4.class)
public class DataAndPracticeTest {
    private Context context;
    private QuestionRepository repository;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        repository = new QuestionRepository(context);
    }

    public static Matcher<View> withIndex(final Matcher<View> matcher, final int index) {
        return new TypeSafeMatcher<View>() {
            int currentIndex = 0;

            @Override
            public void describeTo(Description description) {
                description.appendText("with index: ");
                description.appendValue(index);
                matcher.describeTo(description);
            }

            @Override
            public boolean matchesSafely(View view) {
                return matcher.matches(view) && currentIndex++ == index;
            }
        };
    }

    @Test
    public void realBankAndAdminChangesSurviveUpgrade() {
        String name = "bank-" + java.util.UUID.randomUUID() + ".db";
        try (QuizDbHelper helper = new QuizDbHelper(context, name)) {
            QuestionRepository bank = new QuestionRepository(context, helper);
            for (int grade = 1; grade <= 12; grade++) {
                Assert.assertEquals(9, bank.getQuestionsByGradeAndDifficulty(grade, "easy").size());
                Assert.assertEquals(8, bank.getQuestionsByGradeAndDifficulty(grade, "medium").size());
                Assert.assertEquals(8, bank.getQuestionsByGradeAndDifficulty(grade, "hard").size());
            }
            Question first = bank.getQuestionsByGrade(1).get(0);
            Assert.assertEquals("7", first.getCorrectAnswer(true));
            Assert.assertEquals("7", first.getCorrectAnswer(false));
            first.id = 301;
            first.questionVi = "Câu do Admin tạo";
            Assert.assertTrue(bank.insertQuestion(first));
            first.questionEn = "Admin edit";
            Assert.assertTrue(bank.updateQuestion(first));
            Assert.assertEquals(1, bank.searchQuestions("Admin edit", 1).size());
            Assert.assertTrue(bank.setQuestionHidden(1, true));
            Assert.assertTrue(bank.deleteQuestion(2));
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("UPDATE questions SET subject='Logic',question_vi='Câu hỏi lập trình số 1 về Logic dành cho học sinh lớp 1?',"
                    + "question_en='Programming question number 1 about Logic for grade 1?' WHERE id=1");
            db.execSQL("DELETE FROM db_meta WHERE key='question_bank_version'");
            QuestionRepository updated = new QuestionRepository(context, helper);
            Assert.assertEquals(300, helper.getAllQuestionRowCount());
            Assert.assertEquals(24, updated.getQuestionsByGrade(1).size());
            Assert.assertEquals(1, updated.searchQuestions("Admin edit", 1).size());
            Assert.assertTrue(updated.setQuestionHidden(1, false));
            Assert.assertEquals("What is the result of 3 + 4?", updated.getQuestionsByGrade(1).get(0).questionEn);
            for (Question q : updated.getQuestionsByGrade(1)) Assert.assertNotEquals(2, q.id);
        } finally {
            context.deleteDatabase(name);
        }
    }

    @Test
    public void importIsAtomicAndRestoresHiddenQuestions() throws Exception {
        String name = "roundtrip-" + java.util.UUID.randomUUID() + ".db";
        try (QuizDbHelper helper = new QuizDbHelper(context, name)) {
            QuestionRepository bank = new QuestionRepository(context, helper);
            bank.setQuestionHidden(1, true);
            String backup = bank.exportQuestionsToJson();
            org.json.JSONArray rows = new org.json.JSONObject(backup).getJSONArray("questions");
            Assert.assertEquals(300, rows.length());
            helper.getWritableDatabase().delete("questions", null, null);
            rows.getJSONObject(1).remove("explanationEn");
            String mixed = new org.json.JSONObject().put("questions", rows).toString();
            Assert.assertFalse(bank.importQuestionsFromJson(mixed).isValid);
            Assert.assertEquals(0, helper.getAllQuestionRowCount());
            Assert.assertTrue(bank.importQuestionsFromJson(backup).isValid);
            Assert.assertEquals(backup, bank.exportQuestionsToJson());
            Assert.assertFalse(bank.importQuestionsFromJson(backup).isValid);
            Assert.assertEquals(300, helper.getAllQuestionRowCount());
        } finally {
            context.deleteDatabase(name);
        }
    }

    @Test
    public void strictJsonAndBilingualExport() throws Exception {
        String exported = repository.exportQuestionsToJson();
        Assert.assertTrue(com.vietanh.bilingualquiz.util.JsonQuestionValidator.validate(exported).isValid);
        org.json.JSONObject item = new org.json.JSONObject(exported).getJSONArray("questions").getJSONObject(0);
        for (String field : new String[]{"id", "grade", "correctIndex", "explanationEn", "subject", "optionsEn"}) {
            org.json.JSONObject bad = new org.json.JSONObject(item.toString());
            if (field.equals("optionsEn")) bad.getJSONArray(field).put(0, false);
            else if (field.equals("explanationEn")) bad.remove(field);
            else if (field.equals("grade")) bad.put(field, 1.5);
            else if (field.equals("subject")) bad.put(field, 42);
            else bad.put(field, "1");
            String json = new org.json.JSONObject().put("questions", new org.json.JSONArray().put(bad)).toString();
            Assert.assertFalse(field, com.vietanh.bilingualquiz.util.JsonQuestionValidator.validate(json).isValid);
        }
    }

    @Test
    public void examLimitsDuplicatesAndScoresSkippedAnswers() {
        List<Question> bank = new java.util.ArrayList<>(repository.getQuestionsByGrade(1).subList(0, 3));
        bank.add(bank.get(0));
        List<Question> exam = com.vietanh.bilingualquiz.data.ExamEngine.generateExam(bank, 8);
        Assert.assertEquals(3, exam.size());
        int[] choices = {exam.get(0).correctIndex, (exam.get(1).correctIndex + 1) % 4, -1};
        com.vietanh.bilingualquiz.data.ExamEngine.ExamResult result =
                com.vietanh.bilingualquiz.data.ExamEngine.gradeExam(exam, choices, true);
        Assert.assertEquals(1, result.correctCount);
        Assert.assertEquals(1, result.wrongCount);
        Assert.assertEquals(1, result.unansweredCount);
        Assert.assertEquals(10.0 / 3, result.scoreOutOf10, 0.0001);
    }

    @Test
    public void test1_seedOnceNoDuplicate() {
        repository.seedAssetsIfNeeded();
        int count1 = repository.getTotalQuestionCount();

        repository.seedAssetsIfNeeded();
        int count2 = repository.getTotalQuestionCount();

        Assert.assertEquals("Question count should not duplicate when seeding twice", count1, count2);
        Assert.assertTrue("Total questions should be greater than 0", count1 > 0);
    }

    @Test
    public void test2_getQuestionsByGrade() {
        repository.seedAssetsIfNeeded();

        List<Question> grade8Questions = repository.getQuestionsByGrade(8);
        List<Question> grade11Questions = repository.getQuestionsByGrade(11);
        List<Question> grade12Questions = repository.getQuestionsByGrade(12);

        Assert.assertFalse("Grade 8 questions should not be empty", grade8Questions.isEmpty());
        for (Question q : grade8Questions) {
            Assert.assertEquals("All questions in grade 8 list must have grade = 8", 8, q.grade);
        }

        Assert.assertFalse("Grade 11 questions should not be empty", grade11Questions.isEmpty());
        for (Question q : grade11Questions) {
            Assert.assertEquals("All questions in grade 11 list must have grade = 11", 11, q.grade);
        }

        Assert.assertFalse("Grade 12 questions should not be empty", grade12Questions.isEmpty());
        for (Question q : grade12Questions) {
            Assert.assertEquals("All questions in grade 12 list must have grade = 12", 12, q.grade);
        }
    }

    @Test
    public void test3_bilingualContentNotNullOrEmpty() {
        repository.seedAssetsIfNeeded();

        int[] grades = {8, 11, 12};
        for (int grade : grades) {
            List<Question> questions = repository.getQuestionsByGrade(grade);
            for (Question q : questions) {
                Assert.assertNotNull("Question ID " + q.id + " questionVi is null", q.questionVi);
                Assert.assertFalse("Question ID " + q.id + " questionVi is empty", q.questionVi.trim().isEmpty());

                Assert.assertNotNull("Question ID " + q.id + " questionEn is null", q.questionEn);
                Assert.assertFalse("Question ID " + q.id + " questionEn is empty", q.questionEn.trim().isEmpty());

                Assert.assertNotNull("Question ID " + q.id + " optionsVi is null", q.optionsVi);
                Assert.assertEquals("Question ID " + q.id + " optionsVi count must be 4", Question.OPTION_COUNT, q.optionsVi.length);

                Assert.assertNotNull("Question ID " + q.id + " optionsEn is null", q.optionsEn);
                Assert.assertEquals("Question ID " + q.id + " optionsEn count must be 4", Question.OPTION_COUNT, q.optionsEn.length);

                for (int i = 0; i < Question.OPTION_COUNT; i++) {
                    String optVi = q.getOption(i, true);
                    String optEn = q.getOption(i, false);

                    Assert.assertNotNull("Option VI at index " + i + " is null", optVi);
                    Assert.assertFalse("Option VI at index " + i + " is empty", optVi.trim().isEmpty());

                    Assert.assertNotNull("Option EN at index " + i + " is null", optEn);
                    Assert.assertFalse("Option EN at index " + i + " is empty", optEn.trim().isEmpty());
                }

                Assert.assertNotNull("ExplanationVi is null for question ID " + q.id, q.explanationVi);
                Assert.assertFalse("ExplanationVi is empty for question ID " + q.id, q.explanationVi.trim().isEmpty());

                Assert.assertNotNull("ExplanationEn is null for question ID " + q.id, q.explanationEn);
                Assert.assertFalse("ExplanationEn is empty for question ID " + q.id, q.explanationEn.trim().isEmpty());
            }
        }
    }

    @Test
    public void test4_quizActivityShowsExplanation() {
        repository.seedAssetsIfNeeded();

        Intent intent = new Intent(context, QuizActivity.class);
        intent.putExtra("grade", 8);

        try (ActivityScenario<QuizActivity> scenario = ActivityScenario.launch(intent)) {
            // Click the first RadioButton choice (index 0)
            onView(withIndex(allOf(isAssignableFrom(RadioButton.class), isDisplayed()), 0))
                    .perform(click());

            // Click submit button ("Nộp đáp án" or "Submit Answer")
            onView(allOf(anyOf(withText("Nộp đáp án"), withText("Submit Answer")), isDisplayed()))
                    .perform(click());

            // Verify explanation header / container is displayed
            onView(allOf(anyOf(withText("GIẢI THÍCH CHI TIẾT"), withText("DETAILED EXPLANATION")), isDisplayed()))
                    .check(matches(isDisplayed()));
        }
    }

    @Test
    public void test5_allGradesHave25Questions() {
        repository.seedAssetsIfNeeded();
        Assert.assertEquals("Total question count should be 300", 300, repository.getTotalQuestionCount());

        for (int g = 1; g <= 12; g++) {
            List<Question> list = repository.getQuestionsByGrade(g);
            Assert.assertEquals("Grade " + g + " should have exactly 25 questions", 25, list.size());
        }
    }

    @Test
    public void test6_verifyFreshSeed300QuestionsAndDifficulties() {
        repository.seedAssetsIfNeeded();
        Assert.assertEquals(300, repository.getTotalQuestionCount());

        boolean hasEasy = false;
        boolean hasMedium = false;
        boolean hasHard = false;

        List<Question> allQuestions = repository.getAllQuestions(0);
        for (Question q : allQuestions) {
            String norm = Question.normalizeDifficulty(q.difficulty);
            if ("easy".equals(norm)) hasEasy = true;
            if ("medium".equals(norm)) hasMedium = true;
            if ("hard".equals(norm)) hasHard = true;
        }

        Assert.assertTrue("DB must contain easy questions", hasEasy);
        Assert.assertTrue("DB must contain medium questions", hasMedium);
        Assert.assertTrue("DB must contain hard questions", hasHard);
    }

    @Test
    public void test7_verifyGetQuestionsByGradeAndDifficulty() {
        repository.seedAssetsIfNeeded();

        List<Question> allGrade8 = repository.getQuestionsByGradeAndDifficulty(8, "all");
        List<Question> viAllGrade8 = repository.getQuestionsByGradeAndDifficulty(8, "tất cả");
        List<Question> nullGrade8 = repository.getQuestionsByGradeAndDifficulty(8, null);

        Assert.assertEquals(25, allGrade8.size());
        Assert.assertEquals(25, viAllGrade8.size());
        Assert.assertEquals(25, nullGrade8.size());

        List<Question> easyGrade8 = repository.getQuestionsByGradeAndDifficulty(8, "easy");
        List<Question> mediumGrade8 = repository.getQuestionsByGradeAndDifficulty(8, "medium");
        List<Question> hardGrade8 = repository.getQuestionsByGradeAndDifficulty(8, "hard");

        int filteredTotal = easyGrade8.size() + mediumGrade8.size() + hardGrade8.size();
        Assert.assertEquals("Sum of filtered difficulties must equal total 25 questions for grade 8", 25, filteredTotal);
    }

    @Test
    public void test8_verifyExamAnswersListAnd8ParamConstructor() {
        String dbName = "test_exam_ans.db";
        context.deleteDatabase(dbName);
        try {
            QuizDbHelper helper = new QuizDbHelper(context, dbName);

            ExamAnswer ans1 = new ExamAnswer(1, "Câu hỏi 1 (VI)", "Question 1 (EN)", "A", "A", "Giải thích", true, false);
            ExamAnswer ans2 = new ExamAnswer(2, "Câu hỏi 2 (VI)", "Question 2 (EN)", "B", "C", "Giải thích 2", false, false);

            helper.saveExamAnswer(1001L, ans1);
            helper.saveExamAnswer(1001L, ans2);

            List<ExamAnswer> list = helper.getExamAnswers(1001L);
            Assert.assertNotNull(list);
            Assert.assertEquals(2, list.size());

            ExamAnswer a1 = list.get(0);
            Assert.assertEquals(1, a1.questionId);
            Assert.assertEquals("Câu hỏi 1 (VI)", a1.questionVi);
            Assert.assertEquals("Question 1 (EN)", a1.questionEn);
            Assert.assertEquals("A", a1.selectedAnswer);
            Assert.assertEquals("A", a1.correctAnswer);
            Assert.assertTrue(a1.isCorrect);
            Assert.assertFalse(a1.isUnanswered);

            ExamAnswer a2 = list.get(1);
            Assert.assertEquals(2, a2.questionId);
            Assert.assertFalse(a2.isCorrect);

            helper.close();
        } finally {
            context.deleteDatabase(dbName);
        }
    }

    // --- DB Migration v9 Instrumented Tests ---

    @Test
    public void testUpgradeFromV3ToV9() {
        String dbName = "test_mig_v3.db";
        context.deleteDatabase(dbName);
        try {
            SQLiteDatabase db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null);
            db.setVersion(3);
            db.execSQL("CREATE TABLE attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE wrong_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("INSERT INTO attempts (grade, score, total, created_at) VALUES (8, 10, 10, 1000)");
            db.execSQL("INSERT INTO wrong_questions (question_id, grade, question_vi, created_at) VALUES (1, 8, 'Câu hỏi v3', 1000)");
            db.close();

            QuizDbHelper helper = new QuizDbHelper(context, dbName);
            SQLiteDatabase upgradedDb = helper.getWritableDatabase();

            Assert.assertTrue("attempts table should exist", QuizDbHelper.hasTable(upgradedDb, "attempts"));
            Assert.assertTrue("wrong_questions table should exist", QuizDbHelper.hasTable(upgradedDb, "wrong_questions"));
            Assert.assertTrue("exam_answers table should exist", QuizDbHelper.hasTable(upgradedDb, "exam_answers"));
            Assert.assertTrue("user_answers table should exist", QuizDbHelper.hasTable(upgradedDb, "user_answers"));
            Assert.assertTrue("questions table should exist", QuizDbHelper.hasTable(upgradedDb, "questions"));
            Assert.assertTrue("db_meta table should exist", QuizDbHelper.hasTable(upgradedDb, "db_meta"));

            Assert.assertEquals("Old attempt records must be intact", 1, helper.getAttemptCount());

            String seededVal = QuizDbHelper.getMeta(upgradedDb, "assets_seeded");
            Assert.assertNotEquals("assets_seeded in db_meta must NOT be forced to '1' for v3 migration", "1", seededVal);

            upgradedDb.close();
            helper.close();
        } finally {
            context.deleteDatabase(dbName);
        }
    }

    @Test
    public void testUpgradeFromV6ToV9() {
        String dbName = "test_mig_v6.db";
        context.deleteDatabase(dbName);
        try {
            SQLiteDatabase db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null);
            db.setVersion(6);
            db.execSQL("CREATE TABLE attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE wrong_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE questions (id INTEGER PRIMARY KEY, grade INTEGER NOT NULL, subject TEXT, question_vi TEXT NOT NULL, question_en TEXT, option_0 TEXT, option_1 TEXT, option_2 TEXT, option_3 TEXT, correct_index INTEGER NOT NULL, explanation TEXT, is_hidden INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE user_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, selected_index INTEGER NOT NULL, is_correct INTEGER NOT NULL, timestamp INTEGER NOT NULL)");

            for (int g = 1; g <= 12; g++) {
                db.execSQL("INSERT INTO questions (id, grade, subject, question_vi, question_en, option_0, option_1, option_2, option_3, correct_index, explanation, is_hidden) VALUES ("
                        + g + ", " + g + ", 'Subject " + g + "', 'Câu hỏi " + g + "', 'Question " + g + "', "
                        + "'1/2 / half', '2 / 2', '3 / 3', '4 / 4', 0, "
                        + "'1/2 bằng 0.5 / 1/2 equals 0.5', 0)");
            }
            db.close();

            QuizDbHelper helper = new QuizDbHelper(context, dbName);
            SQLiteDatabase upgradedDb = helper.getWritableDatabase();

            Assert.assertEquals(12, helper.getAllQuestionRowCount());

            QuestionRepository repo = new QuestionRepository(context, helper);
            List<Question> qList = repo.getAllQuestions(0);
            Assert.assertEquals(12, qList.size());

            for (Question q : qList) {
                Assert.assertNotNull(q.questionVi);
                Assert.assertFalse(q.questionVi.trim().isEmpty());
                Assert.assertNotNull(q.questionEn);
                Assert.assertFalse(q.questionEn.trim().isEmpty());

                for (int j = 0; j < Question.OPTION_COUNT; j++) {
                    Assert.assertNotNull(q.optionsVi[j]);
                    Assert.assertFalse(q.optionsVi[j].trim().isEmpty());
                    Assert.assertNotNull(q.optionsEn[j]);
                    Assert.assertFalse(q.optionsEn[j].trim().isEmpty());
                }

                Assert.assertNotNull(q.explanationVi);
                Assert.assertFalse(q.explanationVi.trim().isEmpty());
                Assert.assertNotNull(q.explanationEn);
                Assert.assertFalse(q.explanationEn.trim().isEmpty());
            }

            Question q1 = qList.get(0);
            Assert.assertEquals("1/2", q1.optionsVi[0]);
            Assert.assertEquals("half", q1.optionsEn[0]);
            Assert.assertEquals("1/2 bằng 0.5", q1.explanationVi);
            Assert.assertEquals("1/2 equals 0.5", q1.explanationEn);

            Assert.assertEquals("assets_seeded should be 1", "1", QuizDbHelper.getMeta(upgradedDb, "assets_seeded"));

            upgradedDb.close();
            helper.close();
        } finally {
            context.deleteDatabase(dbName);
        }
    }

    @Test
    public void testUpgradeFromV7MinhToV9() {
        String dbName = "test_mig_v7_minh.db";
        context.deleteDatabase(dbName);
        try {
            SQLiteDatabase db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null);
            db.setVersion(7);
            db.execSQL("CREATE TABLE attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE wrong_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE questions (id INTEGER PRIMARY KEY, grade INTEGER NOT NULL, subject TEXT, question_vi TEXT NOT NULL, question_en TEXT, option_vi_0 TEXT, option_vi_1 TEXT, option_vi_2 TEXT, option_vi_3 TEXT, option_en_0 TEXT, option_en_1 TEXT, option_en_2 TEXT, option_en_3 TEXT, correct_index INTEGER NOT NULL, explanation_vi TEXT, explanation_en TEXT, is_hidden INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE user_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, selected_index INTEGER NOT NULL, is_correct INTEGER NOT NULL, timestamp INTEGER NOT NULL)");

            for (int id = 2; id <= 300; id++) {
                int g = ((id - 1) % 12) + 1;
                String qVi = (id == 2) ? "Câu 2 đã sửa" : ("Câu " + id);
                int isHidden = (id == 3) ? 1 : 0;
                db.execSQL("INSERT INTO questions (id, grade, subject, question_vi, question_en, option_vi_0, option_vi_1, option_vi_2, option_vi_3, option_en_0, option_en_1, option_en_2, option_en_3, correct_index, explanation_vi, explanation_en, is_hidden) VALUES ("
                        + id + ", " + g + ", 'Subject', '" + qVi + "', 'Question " + id + "', "
                        + "'A_VI', 'B_VI', 'C_VI', 'D_VI', 'A_EN', 'B_EN', 'C_EN', 'D_EN', 0, "
                        + "'Exp_VI', 'Exp_EN', " + isHidden + ")");
            }
            db.close();

            QuizDbHelper helper = new QuizDbHelper(context, dbName);
            SQLiteDatabase upgradedDb = helper.getWritableDatabase();

            QuestionRepository repo = new QuestionRepository(context, helper);

            Assert.assertEquals("Row count in questions table must remain 299", 299, helper.getAllQuestionRowCount());

            List<Question> allQ = repo.getAllQuestions(0);
            Assert.assertEquals(299, allQ.size());

            boolean hasId1 = false;
            Question q2 = null;
            Question q3 = null;
            for (Question q : allQ) {
                if (q.id == 1) hasId1 = true;
                if (q.id == 2) q2 = q;
                if (q.id == 3) q3 = q;
                Assert.assertNotNull(q.difficulty);
                Assert.assertTrue("medium".equals(q.difficulty) || "easy".equals(q.difficulty) || "hard".equals(q.difficulty));
            }

            Assert.assertFalse("Deleted ID 1 must not be resurrected", hasId1);
            Assert.assertNotNull("Edited Question ID 2 must exist", q2);
            Assert.assertEquals("Câu 2 đã sửa", q2.questionVi);
            Assert.assertNotNull("Hidden Question ID 3 must exist", q3);
            Assert.assertTrue("Question ID 3 must remain hidden", q3.isHidden);

            upgradedDb.close();
            helper.close();
        } finally {
            context.deleteDatabase(dbName);
        }
    }

    @Test
    public void testUpgradeFromV8AnToV9() {
        String dbName = "test_mig_v8_an.db";
        context.deleteDatabase(dbName);
        try {
            SQLiteDatabase db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null);
            db.setVersion(8);
            db.execSQL("CREATE TABLE attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE wrong_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE exam_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, attempt_id INTEGER NOT NULL, question_id INTEGER NOT NULL, question_vi TEXT, question_en TEXT, selected_answer TEXT, correct_answer TEXT, explanation TEXT, is_correct INTEGER NOT NULL, is_unanswered INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE user_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, selected_index INTEGER NOT NULL, is_correct INTEGER NOT NULL, timestamp INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE questions (id INTEGER PRIMARY KEY, grade INTEGER NOT NULL, subject TEXT, question_vi TEXT NOT NULL, question_en TEXT, option_vi_0 TEXT, option_vi_1 TEXT, option_vi_2 TEXT, option_vi_3 TEXT, option_en_0 TEXT, option_en_1 TEXT, option_en_2 TEXT, option_en_3 TEXT, correct_index INTEGER NOT NULL, explanation_vi TEXT, explanation_en TEXT, difficulty TEXT DEFAULT 'medium', is_hidden INTEGER DEFAULT 0)");

            db.execSQL("INSERT INTO questions (id, grade, subject, question_vi, question_en, option_vi_0, option_vi_1, option_vi_2, option_vi_3, option_en_0, option_en_1, option_en_2, option_en_3, correct_index, explanation_vi, explanation_en, difficulty, is_hidden) VALUES "
                    + "(1, 8, 'Math', 'Câu 1 Khó', 'Q1 Hard', 'A', 'B', 'C', 'D', 'A_EN', 'B_EN', 'C_EN', 'D_EN', 0, 'Exp_VI', 'Exp_EN', 'hard', 0)");
            db.execSQL("INSERT INTO questions (id, grade, subject, question_vi, question_en, option_vi_0, option_vi_1, option_vi_2, option_vi_3, option_en_0, option_en_1, option_en_2, option_en_3, correct_index, explanation_vi, explanation_en, difficulty, is_hidden) VALUES "
                    + "(2, 8, 'Math', 'Câu 2 Dễ', 'Q2 Easy', 'A', 'B', 'C', 'D', 'A_EN', 'B_EN', 'C_EN', 'D_EN', 1, 'Exp_VI', 'Exp_EN', 'easy', 0)");

            db.execSQL("INSERT INTO exam_answers (attempt_id, question_id, question_vi, question_en, selected_answer, correct_answer, explanation, is_correct, is_unanswered) VALUES "
                    + "(100, 1, 'Câu 1 Khó', 'Q1 Hard', 'A', 'A', 'Exp_VI', 1, 0)");
            db.close();

            QuizDbHelper helper = new QuizDbHelper(context, dbName);
            QuestionRepository repo = new QuestionRepository(context, helper);

            Assert.assertEquals(2, helper.getAllQuestionRowCount());

            List<Question> list = repo.getAllQuestions(0);
            Assert.assertEquals(2, list.size());

            Question q1 = list.get(0);
            Question q2 = list.get(1);

            Assert.assertEquals("hard", q1.difficulty);
            Assert.assertEquals("easy", q2.difficulty);

            List<ExamAnswer> examAnswersList = helper.getExamAnswers(100);
            Assert.assertNotNull(examAnswersList);
            Assert.assertEquals(1, examAnswersList.size());
            Assert.assertEquals(1, examAnswersList.get(0).questionId);

            helper.close();
        } finally {
            context.deleteDatabase(dbName);
        }
    }

    @Test
    public void testUpgradeFromOldV9WithAllMediumAndSyncedFlag() {
        String dbName = "test_old_v9_all_medium.db";
        context.deleteDatabase(dbName);
        try {
            SQLiteDatabase db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null);
            db.setVersion(9);
            db.execSQL("CREATE TABLE attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE wrong_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE exam_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, attempt_id INTEGER NOT NULL, question_id INTEGER NOT NULL, question_vi TEXT, question_en TEXT, selected_answer TEXT, correct_answer TEXT, explanation TEXT, is_correct INTEGER NOT NULL, is_unanswered INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE user_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, selected_index INTEGER NOT NULL, is_correct INTEGER NOT NULL, timestamp INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE questions (id INTEGER PRIMARY KEY, grade INTEGER NOT NULL, subject TEXT, question_vi TEXT NOT NULL, question_en TEXT, option_vi_0 TEXT, option_vi_1 TEXT, option_vi_2 TEXT, option_vi_3 TEXT, option_en_0 TEXT, option_en_1 TEXT, option_en_2 TEXT, option_en_3 TEXT, correct_index INTEGER NOT NULL, explanation_vi TEXT, explanation_en TEXT, difficulty TEXT DEFAULT 'medium', is_hidden INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE db_meta (\"key\" TEXT PRIMARY KEY, value TEXT)");

            // Set flags simulating old v9 DB where assets_seeded='1' and difficulty_synced='1' were set
            db.execSQL("INSERT INTO db_meta (\"key\", value) VALUES ('assets_seeded', '1')");
            db.execSQL("INSERT INTO db_meta (\"key\", value) VALUES ('difficulty_synced', '1')");

            // Insert 299 questions (IDs 2..300, ID 1 deleted by Admin), all having difficulty = 'medium'
            for (int id = 2; id <= 300; id++) {
                int g = ((id - 1) % 12) + 1;
                int isHidden = (id == 3) ? 1 : 0;
                db.execSQL("INSERT INTO questions (id, grade, subject, question_vi, question_en, option_vi_0, option_vi_1, option_vi_2, option_vi_3, option_en_0, option_en_1, option_en_2, option_en_3, correct_index, explanation_vi, explanation_en, difficulty, is_hidden) VALUES ("
                        + id + ", " + g + ", 'Subject', 'Câu " + id + "', 'Question " + id + "', "
                        + "'A_VI', 'B_VI', 'C_VI', 'D_VI', 'A_EN', 'B_EN', 'C_EN', 'D_EN', 0, "
                        + "'Exp_VI', 'Exp_EN', 'medium', " + isHidden + ")");
            }

            db.execSQL("INSERT INTO attempts (grade, score, total, created_at) VALUES (8, 10, 10, 1000)");
            db.execSQL("INSERT INTO exam_answers (attempt_id, question_id, question_vi, question_en, selected_answer, correct_answer, explanation, is_correct, is_unanswered) VALUES "
                    + "(100, 2, 'Câu 2', 'Question 2', 'A', 'A', 'Exp_VI', 1, 0)");
            db.close();

            // Instantiate QuestionRepository on this old v9 DB
            QuestionRepository repo = new QuestionRepository(context, dbName);
            QuizDbHelper helper = new QuizDbHelper(context, dbName);

            // Assert row count remains 299 (ID 1 NOT resurrected)
            Assert.assertEquals("Row count in questions table must remain 299", 299, helper.getAllQuestionRowCount());

            // Assert attempts and exam_answers intact
            Assert.assertEquals(1, helper.getAttemptCount());
            List<ExamAnswer> examList = helper.getExamAnswers(100);
            Assert.assertEquals(1, examList.size());

            // Assert hidden question ID 3 is still hidden
            List<Question> allQ = repo.getAllQuestions(0);
            Assert.assertEquals(299, allQ.size());
            Question q3 = null;
            boolean hasEasyOrHard = false;
            for (Question q : allQ) {
                if (q.id == 3) q3 = q;
                String norm = Question.normalizeDifficulty(q.difficulty);
                if ("easy".equals(norm) || "hard".equals(norm)) {
                    hasEasyOrHard = true;
                }
            }

            Assert.assertNotNull("Hidden question ID 3 must exist", q3);
            Assert.assertTrue("Question ID 3 must remain hidden", q3.isHidden);

            // Assert difficulty sync updated questions so that easy/hard exist
            Assert.assertTrue("After sync, easy or hard questions must exist in DB", hasEasyOrHard);

            // Assert difficulty_synced_v3 is now '1'
            SQLiteDatabase readDb = helper.getReadableDatabase();
            Assert.assertEquals("1", QuizDbHelper.getMeta(readDb, "difficulty_synced_v3"));

            readDb.close();
            helper.close();
        } finally {
            context.deleteDatabase(dbName);
        }
    }

    @Test
    public void testUpgradeFromPartiallyEditedOldV9() {
        String dbName = "test_partially_edited_old_v9.db";
        context.deleteDatabase(dbName);
        try {
            SQLiteDatabase db = context.openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null);
            db.setVersion(9);
            db.execSQL("CREATE TABLE attempts (id INTEGER PRIMARY KEY AUTOINCREMENT, grade INTEGER NOT NULL, score INTEGER NOT NULL, total INTEGER NOT NULL, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE wrong_questions (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, grade INTEGER NOT NULL, question_vi TEXT NOT NULL, question_en TEXT, correct_answer TEXT, correct_answer_vi TEXT, correct_answer_en TEXT, explanation_vi TEXT, explanation_en TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE exam_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, attempt_id INTEGER NOT NULL, question_id INTEGER NOT NULL, question_vi TEXT, question_en TEXT, selected_answer TEXT, correct_answer TEXT, explanation TEXT, is_correct INTEGER NOT NULL, is_unanswered INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE user_answers (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id INTEGER NOT NULL, selected_index INTEGER NOT NULL, is_correct INTEGER NOT NULL, timestamp INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE questions (id INTEGER PRIMARY KEY, grade INTEGER NOT NULL, subject TEXT, question_vi TEXT NOT NULL, question_en TEXT, option_vi_0 TEXT, option_vi_1 TEXT, option_vi_2 TEXT, option_vi_3 TEXT, option_en_0 TEXT, option_en_1 TEXT, option_en_2 TEXT, option_en_3 TEXT, correct_index INTEGER NOT NULL, explanation_vi TEXT, explanation_en TEXT, difficulty TEXT DEFAULT 'medium', is_hidden INTEGER DEFAULT 0)");
            db.execSQL("CREATE TABLE db_meta (\"key\" TEXT PRIMARY KEY, value TEXT)");

            // Simulate old v9 DB flags
            db.execSQL("INSERT INTO db_meta (\"key\", value) VALUES ('assets_seeded', '1')");
            db.execSQL("INSERT INTO db_meta (\"key\", value) VALUES ('difficulty_synced', '1')");
            db.execSQL("INSERT INTO db_meta (\"key\", value) VALUES ('difficulty_synced_v2', '1')");

            // Insert 299 questions (IDs 2..300, ID 1 deleted by Admin): 298 medium, 1 manually set to 'hard' (ID 2)
            for (int id = 2; id <= 300; id++) {
                int g = ((id - 1) % 12) + 1;
                int isHidden = (id == 3) ? 1 : 0;
                String diff = (id == 2) ? "hard" : "medium";
                db.execSQL("INSERT INTO questions (id, grade, subject, question_vi, question_en, option_vi_0, option_vi_1, option_vi_2, option_vi_3, option_en_0, option_en_1, option_en_2, option_en_3, correct_index, explanation_vi, explanation_en, difficulty, is_hidden) VALUES ("
                        + id + ", " + g + ", 'Subject', 'Câu " + id + "', 'Question " + id + "', "
                        + "'A_VI', 'B_VI', 'C_VI', 'D_VI', 'A_EN', 'B_EN', 'C_EN', 'D_EN', 0, "
                        + "'Exp_VI', 'Exp_EN', '" + diff + "', " + isHidden + ")");
            }

            db.execSQL("INSERT INTO attempts (grade, score, total, created_at) VALUES (8, 10, 10, 1000)");
            db.execSQL("INSERT INTO exam_answers (attempt_id, question_id, question_vi, question_en, selected_answer, correct_answer, explanation, is_correct, is_unanswered) VALUES "
                    + "(100, 2, 'Câu 2', 'Question 2', 'A', 'A', 'Exp_VI', 1, 0)");
            db.close();

            // Instantiate QuestionRepository on this partially edited v9 DB
            QuestionRepository repo = new QuestionRepository(context, dbName);
            QuizDbHelper helper = new QuizDbHelper(context, dbName);

            // Assert total row count remains 299 (ID 1 NOT resurrected)
            Assert.assertEquals("Row count in questions table must remain 299", 299, helper.getAllQuestionRowCount());

            // Assert attempts and exam_answers intact
            Assert.assertEquals(1, helper.getAttemptCount());
            List<ExamAnswer> examList = helper.getExamAnswers(100);
            Assert.assertEquals(1, examList.size());

            List<Question> allQ = repo.getAllQuestions(0);
            Assert.assertEquals(299, allQ.size());

            Question q2 = null;
            Question q3 = null;
            boolean hasEasy = false;
            boolean hasHard = false;
            for (Question q : allQ) {
                if (q.id == 2) q2 = q;
                if (q.id == 3) q3 = q;
                String norm = Question.normalizeDifficulty(q.difficulty);
                if ("easy".equals(norm)) hasEasy = true;
                if ("hard".equals(norm)) hasHard = true;
            }

            Assert.assertNotNull("Edited Question ID 2 must exist", q2);
            Assert.assertEquals("Question ID 2 manually set to hard must remain hard", "hard", q2.difficulty);

            Assert.assertNotNull("Hidden Question ID 3 must exist", q3);
            Assert.assertTrue("Question ID 3 must remain hidden", q3.isHidden);

            // Assert easy questions now exist after sync
            Assert.assertTrue("After sync, easy questions must exist in DB", hasEasy);
            Assert.assertTrue("After sync, hard questions must exist in DB", hasHard);

            // Assert difficulty_synced_v3 in db_meta is now '1'
            SQLiteDatabase readDb = helper.getReadableDatabase();
            Assert.assertEquals("1", QuizDbHelper.getMeta(readDb, "difficulty_synced_v3"));

            // Second phase: edit a question (e.g. ID 2) to 'medium', re-instantiate repo, and verify it stays 'medium' (no re-syncing)
            repo.updateQuestion(new Question(2, q2.grade, q2.subject, q2.questionVi, q2.questionEn, q2.optionsVi, q2.optionsEn, q2.correctIndex, q2.explanationVi, q2.explanationEn, "medium", q2.isHidden));

            readDb.close();
            helper.close();

            // Re-instantiate repo on same DB
            QuestionRepository repo2 = new QuestionRepository(context, dbName);
            List<Question> allQ2 = repo2.getAllQuestions(0);
            Question q2Updated = null;
            for (Question q : allQ2) {
                if (q.id == 2) q2Updated = q;
            }
            Assert.assertNotNull("Question ID 2 must exist", q2Updated);
            Assert.assertEquals("Manually updated difficulty 'medium' must NOT be re-synced", "medium", q2Updated.difficulty);

        } finally {
            context.deleteDatabase(dbName);
        }
    }

    @Test
    public void mixedLegacyBankKeepsManualMedium() {
        String name = "mixed_legacy_difficulty_test.db";
        context.deleteDatabase(name);
        try (QuizDbHelper helper = new QuizDbHelper(context, name)) {
            new QuestionRepository(context, helper);
            SQLiteDatabase db = helper.getWritableDatabase();
            // Simulate the previous v9 release, before edits were tracked.
            db.execSQL("UPDATE questions SET difficulty_customized=NULL");
            db.execSQL("UPDATE questions SET difficulty='medium' WHERE id=1");
            db.execSQL("DELETE FROM db_meta WHERE key='difficulty_synced_v3'");
            QuestionRepository upgraded = new QuestionRepository(context, helper);
            Assert.assertEquals("medium", upgraded.getAllQuestions(1).get(0).difficulty);
            Assert.assertEquals(300, helper.getAllQuestionRowCount());
        } finally {
            context.deleteDatabase(name);
        }
    }

    @Test
    public void adminMediumSurvivesResyncAndReopen() {
        String name = "admin_difficulty_test.db";
        context.deleteDatabase(name);
        try {
            try (QuizDbHelper helper = new QuizDbHelper(context, name)) {
                QuestionRepository repo = new QuestionRepository(context, helper);
                SQLiteDatabase db = helper.getWritableDatabase();
                db.execSQL("UPDATE questions SET difficulty='medium', difficulty_customized=NULL");
                Question edited = repo.getAllQuestions(1).get(0);
                Assert.assertEquals(1, edited.id);
                edited.difficulty = "medium";
                Assert.assertTrue(repo.updateQuestion(edited));
                db.execSQL("DELETE FROM db_meta WHERE key='difficulty_synced_v3'");
            }
            try (QuizDbHelper helper = new QuizDbHelper(context, name)) {
                QuestionRepository repo = new QuestionRepository(context, helper);
                Assert.assertEquals("medium", repo.getAllQuestions(1).get(0).difficulty);
                Assert.assertEquals(8, repo.getQuestionsByGradeAndDifficulty(1, "easy").size());
                Assert.assertEquals(8, repo.getQuestionsByGradeAndDifficulty(1, "hard").size());
                Assert.assertEquals("1", helper.getMeta("difficulty_synced_v3"));
            }
        } finally {
            context.deleteDatabase(name);
        }
    }

    @Test
    public void historyOnlyOffersReviewForSavedAnswers() {
        String name = "history_review_test.db";
        context.deleteDatabase(name);
        try (QuizDbHelper helper = new QuizDbHelper(context, name)) {
            long practice = helper.saveAttempt(1, 1, 1);
            long exam = helper.saveAttempt(1, 0, 1);
            helper.saveExamAnswer(exam, new ExamAnswer(1, "VI", "EN", "", "A", "Why", false, true));
            try (android.database.Cursor rows = helper.getAttemptHistory()) {
                int details = rows.getColumnIndexOrThrow("has_answers");
                Assert.assertEquals(2, rows.getCount());
                Assert.assertTrue(rows.moveToFirst());
                Assert.assertEquals(exam, rows.getLong(0));
                Assert.assertEquals(1, rows.getInt(details));
                Assert.assertTrue(rows.moveToNext());
                Assert.assertEquals(practice, rows.getLong(0));
                Assert.assertEquals(0, rows.getInt(details));
            }
        } finally {
            context.deleteDatabase(name);
        }
    }
}
