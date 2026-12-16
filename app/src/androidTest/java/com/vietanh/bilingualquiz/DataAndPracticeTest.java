package com.vietanh.bilingualquiz;

import android.content.Context;
import android.content.Intent;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.Question;
import com.vietanh.bilingualquiz.ui.QuizActivity;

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
            // Click the first option choice in the RadioGroup
            onView(allOf(isAssignableFrom(RadioButton.class), withParent(instanceOf(RadioGroup.class))))
                    .perform(click());

            // Click submit button ("Nộp đáp án" or "Submit Answer")
            try {
                onView(withText("Nộp đáp án")).perform(click());
            } catch (Exception e) {
                onView(withText("Submit Answer")).perform(click());
            }

            // Verify explanation header / container is displayed
            onView(anyOf(withText("GIẢI THÍCH CHI TIẾT"), withText("DETAILED EXPLANATION")))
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
}
