package com.vietanh.bilingualquiz.data;

import com.vietanh.bilingualquiz.model.ExamAnswer;
import com.vietanh.bilingualquiz.model.Question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ExamEngine {

    public static class ExamResult {
        public final int total;
        public final int correctCount;
        public final int wrongCount;
        public final int unansweredCount;
        public final double percentage;
        public final double scoreOutOf10;
        public final List<ExamAnswer> answers;

        public ExamResult(int total, int correctCount, int wrongCount, int unansweredCount,
                          List<ExamAnswer> answers) {
            this.total = total;
            this.correctCount = correctCount;
            this.wrongCount = wrongCount;
            this.unansweredCount = unansweredCount;
            this.percentage = total > 0 ? (correctCount * 100.0 / total) : 0.0;
            this.scoreOutOf10 = total > 0 ? (correctCount * 10.0 / total) : 0.0;
            this.answers = answers;
        }
    }

    /** Sinh đề ngẫu nhiên, đảm bảo không trùng ID và không vượt quá số câu hiện có. */
    public static List<Question> generateExam(List<Question> source, int requestedCount) {
        List<Question> unique = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();
        if (source != null) {
            for (Question q : source) {
                if (q != null && seenIds.add(q.id)) {
                    unique.add(q);
                }
            }
        }
        Collections.shuffle(unique);
        int count = Math.min(Math.max(0, requestedCount), unique.size());
        return new ArrayList<>(unique.subList(0, count));
    }

    /** Chấm điểm toàn bộ bài thi dựa trên mảng đáp án người dùng chọn (-1 là bỏ trống). */
    public static ExamResult gradeExam(List<Question> questions, int[] selectedIndices,
                                       boolean vietnamese) {
        int correct = 0;
        int wrong = 0;
        int unanswered = 0;
        List<ExamAnswer> detailList = new ArrayList<>();

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            int chosen = (selectedIndices != null && i < selectedIndices.length)
                    ? selectedIndices[i] : -1;

            String correctText = q.getCorrectAnswer(vietnamese);
            String explanationText = q.explanation != null ? q.explanation : "";

            if (chosen < 0 || q.options == null || chosen >= q.options.length) {
                unanswered++;
                detailList.add(new ExamAnswer(
                        q.id, q.questionVi, q.questionEn,
                        "", correctText, explanationText, false, true));
            } else {
                boolean isRight = q.isCorrect(chosen);
                if (isRight) correct++;
                else wrong++;
                detailList.add(new ExamAnswer(
                        q.id, q.questionVi, q.questionEn,
                        q.getOption(chosen, vietnamese), correctText, explanationText,
                        isRight, false));
            }
        }
        return new ExamResult(questions.size(), correct, wrong, unanswered, detailList);
    }
}
