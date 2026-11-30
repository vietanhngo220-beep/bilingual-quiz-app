
package com.vietanh.bilingualquiz.model;

public class ExamAnswer {
    public int questionId;
    public String questionVi;
    public String questionEn;
    public String selectedAnswer; // Rỗng nếu bỏ trống
    public String correctAnswer;
    public String explanation;
    public boolean isCorrect;
    public boolean isUnanswered;

    public ExamAnswer(int questionId, String questionVi, String questionEn,
                      String selectedAnswer, String correctAnswer, String explanation,
                      boolean isCorrect, boolean isUnanswered) {
        this.questionId = questionId;
        this.questionVi = questionVi;
        this.questionEn = questionEn;
        this.selectedAnswer = selectedAnswer;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
        this.isCorrect = isCorrect;
        this.isUnanswered = isUnanswered;
    }
}