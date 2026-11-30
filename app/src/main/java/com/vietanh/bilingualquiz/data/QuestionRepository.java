
package com.vietanh.bilingualquiz.data;

import android.content.Context;
import com.vietanh.bilingualquiz.model.Question;
import java.util.ArrayList;
import java.util.List;

public class QuestionRepository {
    private final Context context;

    public QuestionRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public List<Question> getSampleQuestions(int grade) {
        List<Question> list = new ArrayList<>();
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
        q.explanation = "Dữ liệu mẫu để nhóm thay bằng 300 câu hỏi JSON.";
        list.add(q);
        return list;
    }

    public List<Question> getQuestionsForExam(int grade) {
        List<Question> list = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            Question q = new Question();
            q.id = grade * 100 + i;
            q.grade = grade;
            q.subject = "General";
            q.questionVi = "Câu hỏi mẫu số " + i + " cho lớp " + grade + " là gì?";
            q.questionEn = "What is sample question #" + i + " for grade " + grade + "?";
            q.options = new String[]{
                    "Đáp án A / Answer A",
                    "Đáp án B / Answer B",
                    "Đáp án C / Answer C",
                    "Đáp án D / Answer D"
            };
            q.correctIndex = i % 4;
            q.explanation = "Giải thích mẫu cho câu " + i + " (lớp " + grade + ").";
            list.add(q);
        }
        return list;
    }
}