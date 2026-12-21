
package com.vietanh.bilingualquiz.model;

import java.io.Serializable;

public class TestConfig implements Serializable {
    private static final long serialVersionUID = 1L;
    public final int grade;
    public final int questionCount;
    public final int durationMinutes;
    public final String difficulty; // "all", "easy", "medium", "hard"

    public TestConfig(int grade, int questionCount, int durationMinutes, String difficulty) {
        this.grade = grade;
        this.questionCount = questionCount;
        this.durationMinutes = durationMinutes;
        this.difficulty = difficulty;
    }
}