package com.vietanh.bilingualquiz.model;

/** Represents a single question answer in a mock exam attempt. */
public class ExamAnswer {
    public long id;
    public long attemptId;
    public int questionId;
    public String questionVi;
    public String questionEn;
    public String selectedAnswer;
    public String correctAnswer;
    public String explanation;
    public boolean isCorrect;
    public boolean isUnanswered;

    public ExamAnswer() {}

    public ExamAnswer(long attemptId, int questionId, String questionVi, String questionEn,
                      String selectedAnswer, String correctAnswer, String explanation,
                      boolean isCorrect, boolean isUnanswered) {
        this.attemptId = attemptId;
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
