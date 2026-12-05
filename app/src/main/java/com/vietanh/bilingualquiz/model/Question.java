package com.vietanh.bilingualquiz.model;

import java.util.Arrays;

/** Shared data structure for every bilingual multiple-choice question. */
public class Question {
    public static final int OPTION_COUNT = 4;

    public int id;
    public int grade;
    public String subject;
    public String questionVi;
    public String questionEn;
    public String[] options;
    public int correctIndex;
    public String explanation;
    public boolean isHidden;

    public Question() {
        options = new String[OPTION_COUNT];
        isHidden = false;
    }

    public Question(int id, int grade, String subject, String questionVi,
                    String questionEn, String[] options, int correctIndex,
                    String explanation, boolean isHidden) {
        this.id = id;
        this.grade = grade;
        this.subject = subject;
        this.questionVi = questionVi;
        this.questionEn = questionEn;
        this.options = options == null ? new String[OPTION_COUNT] : options;
        this.correctIndex = correctIndex;
        this.explanation = explanation;
        this.isHidden = isHidden;
    }

    public boolean isCorrect(int selectedIndex) {
        return selectedIndex >= 0 && selectedIndex == correctIndex;
    }

    public String getCorrectAnswer() {
        if (options == null || correctIndex < 0 || correctIndex >= options.length) {
            return "";
        }
        return options[correctIndex];
    }

    /** Returns the option in the selected language for the current sample/data format. */
    public String getOption(int index, boolean vietnamese) {
        if (options == null || index < 0 || index >= options.length || options[index] == null) {
            return "";
        }
        String[] parts = options[index].split("\\s*/\\s*", 2);
        if (parts.length < 2) {
            return options[index];
        }
        return vietnamese ? parts[0].trim() : parts[1].trim();
    }

    public String getCorrectAnswer(boolean vietnamese) {
        return getOption(correctIndex, vietnamese);
    }

    public String getExplanation(boolean vietnamese) {
        if (explanation == null || explanation.trim().isEmpty()) {
            return vietnamese ? "Chưa có giải thích chi tiết cho câu hỏi này." : "No detailed explanation available for this question.";
        }
        String[] parts = explanation.split("\\s*/\\s*", 2);
        if (parts.length < 2) {
            return explanation;
        }
        return vietnamese ? parts[0].trim() : parts[1].trim();
    }

    @Override
    public String toString() {
        return "Question{" +
                "id=" + id +
                ", grade=" + grade +
                ", subject='" + subject + '\'' +
                ", options=" + Arrays.toString(options) +
                ", correctIndex=" + correctIndex +
                ", isHidden=" + isHidden +
                '}';
    }
}
