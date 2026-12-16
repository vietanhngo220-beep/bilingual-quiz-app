
package com.vietanh.bilingualquiz.model;

import java.util.Arrays;
import java.util.Locale;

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
    public String difficulty;
    public boolean isHidden;

    public Question() {
        options = new String[OPTION_COUNT];
        difficulty = "medium";
        isHidden = false;
    }

    public Question(int id, int grade, String subject, String questionVi,
                    String questionEn, String[] options, int correctIndex,
                    String explanation, boolean isHidden) {
        this(id, grade, subject, questionVi, questionEn, options,
                correctIndex, explanation, "medium", isHidden);
    }

    public Question(int id, int grade, String subject, String questionVi,
                    String questionEn, String[] options, int correctIndex,
                    String explanation, String difficulty, boolean isHidden) {
        this.id = id;
        this.grade = grade;
        this.subject = subject;
        this.questionVi = questionVi;
        this.questionEn = questionEn;
        this.options = options == null ? new String[OPTION_COUNT] : options;
        this.correctIndex = correctIndex;
        this.explanation = explanation;
        this.difficulty = normalizeDifficulty(difficulty);
        this.isHidden = isHidden;
    }

    public static String normalizeDifficulty(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "medium";
        }
        String val = raw.trim().toLowerCase(Locale.US);
        if ("easy".equals(val) || "de".equals(val) || "dễ".equals(val)) {
            return "easy";
        }
        if ("hard".equals(val) || "kho".equals(val) || "khó".equals(val)) {
            return "hard";
        }
        return "medium";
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
                ", difficulty='" + difficulty + '\'' +
                ", options=" + Arrays.toString(options) +
                ", correctIndex=" + correctIndex +
                ", isHidden=" + isHidden +
                '}';
    }
}