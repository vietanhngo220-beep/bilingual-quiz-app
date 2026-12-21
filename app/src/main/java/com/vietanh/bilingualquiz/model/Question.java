package com.vietanh.bilingualquiz.model;

import java.util.Arrays;

/**
 * Shared data structure for every bilingual multiple-choice question with separate VI/EN fields and difficulty level.
 */
public class Question {
    public static final int OPTION_COUNT = 4;

    public int id;
    public int grade;
    public String subject;
    public String questionVi;
    public String questionEn;
    public String[] optionsVi = new String[OPTION_COUNT];
    public String[] optionsEn = new String[OPTION_COUNT];
    public int correctIndex;
    public String explanationVi;
    public String explanationEn;
    public String difficulty = "medium";
    public boolean isHidden;

    public Question() {
        Arrays.fill(optionsVi, "");
        Arrays.fill(optionsEn, "");
        isHidden = false;
        difficulty = "medium";
    }

    public Question(int id, int grade, String subject, String questionVi, String questionEn,
                    String[] optionsVi, String[] optionsEn, int correctIndex,
                    String explanationVi, String explanationEn, boolean isHidden) {
        this(id, grade, subject, questionVi, questionEn, optionsVi, optionsEn, correctIndex, explanationVi, explanationEn, "medium", isHidden);
    }

    public Question(int id, int grade, String subject, String questionVi, String questionEn,
                    String[] optionsVi, String[] optionsEn, int correctIndex,
                    String explanationVi, String explanationEn, String difficulty, boolean isHidden) {
        this.id = id;
        this.grade = grade;
        this.subject = subject;
        this.questionVi = questionVi;
        this.questionEn = questionEn;
        this.optionsVi = optionsVi != null ? optionsVi : new String[OPTION_COUNT];
        this.optionsEn = optionsEn != null ? optionsEn : new String[OPTION_COUNT];
        this.correctIndex = correctIndex;
        this.explanationVi = explanationVi;
        this.explanationEn = explanationEn;
        this.difficulty = normalizeDifficulty(difficulty);
        this.isHidden = isHidden;
    }

    public static String normalizeDifficulty(String raw) {
        if (raw == null) return "medium";
        String lower = raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (lower.equals("easy") || lower.equals("de") || lower.equals("dễ") || lower.equals("de~")) {
            return "easy";
        }
        if (lower.equals("hard") || lower.equals("kho") || lower.equals("khó")) {
            return "hard";
        }
        return "medium";
    }

    public boolean isCorrect(int selectedIndex) {
        return selectedIndex >= 0 && selectedIndex == correctIndex;
    }

    public String getCorrectAnswer(boolean vietnamese) {
        if (correctIndex < 0 || correctIndex >= OPTION_COUNT) return "";
        return vietnamese ? optionsVi[correctIndex] : optionsEn[correctIndex];
    }

    public String getOption(int index, boolean vietnamese) {
        if (index < 0 || index >= OPTION_COUNT) return "";
        String opt = vietnamese ? optionsVi[index] : optionsEn[index];
        if (opt == null || opt.trim().isEmpty()) {
            opt = vietnamese ? optionsEn[index] : optionsVi[index];
        }
        return opt != null ? opt : "";
    }

    public String getExplanation(boolean vietnamese) {
        String exp = vietnamese ? explanationVi : explanationEn;
        if (exp == null || exp.trim().isEmpty()) {
            exp = vietnamese ? explanationEn : explanationVi;
        }
        if (exp == null || exp.trim().isEmpty()) {
            return vietnamese ? "Chưa có giải thích chi tiết cho câu hỏi này." : "No detailed explanation available for this question.";
        }
        return exp;
    }

    @Override
    public String toString() {
        return "Question{" +
                "id=" + id +
                ", grade=" + grade +
                ", subject='" + subject + '\'' +
                ", optionsVi=" + Arrays.toString(optionsVi) +
                ", optionsEn=" + Arrays.toString(optionsEn) +
                ", correctIndex=" + correctIndex +
                ", difficulty='" + difficulty + '\'' +
                ", isHidden=" + isHidden +
                '}';
    }
}
