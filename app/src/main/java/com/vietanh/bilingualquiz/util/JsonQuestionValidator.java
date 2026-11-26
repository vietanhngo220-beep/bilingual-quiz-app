package com.vietanh.bilingualquiz.util;

import com.vietanh.bilingualquiz.model.Question;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Validates JSON question files before import. */
public class JsonQuestionValidator {

    public static class ValidationResult {
        public final boolean isValid;
        public final List<String> errors;

        public ValidationResult(boolean isValid, List<String> errors) {
            this.isValid = isValid;
            this.errors = errors;
        }
    }

    public static ValidationResult validate(String jsonString) {
        List<String> errors = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();

        try {
            JSONObject root = new JSONObject(jsonString);
            if (!root.has("questions")) {
                errors.add("Missing root 'questions' array.");
                return new ValidationResult(false, errors);
            }

            JSONArray questions = root.getJSONArray("questions");
            for (int i = 0; i < questions.length(); i++) {
                JSONObject obj = questions.optJSONObject(i);
                if (obj == null) {
                    errors.add("Question at index " + i + " is not a valid JSON object.");
                    continue;
                }

                // Check id
                if (!obj.has("id")) {
                    errors.add("Question at index " + i + " is missing required field 'id'.");
                } else {
                    int id = obj.optInt("id", -1);
                    if (id <= 0) {
                        errors.add("Question at index " + i + " has invalid 'id': " + id);
                    } else if (!seenIds.add(id)) {
                        errors.add("Duplicate question id found: " + id);
                    }
                }

                // Check grade
                if (!obj.has("grade")) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing required field 'grade'.");
                } else {
                    int grade = obj.optInt("grade", -1);
                    if (grade < 1 || grade > 12) {
                        errors.add("Question (id=" + obj.optInt("id", i) + ") has invalid 'grade': " + grade + " (must be between 1 and 12).");
                    }
                }

                // Check subject
                if (!obj.has("subject") || obj.optString("subject").trim().isEmpty()) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing or has empty 'subject'.");
                }

                // Check questionVi and questionEn
                if (!obj.has("questionVi") || obj.optString("questionVi").trim().isEmpty()) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing or has empty 'questionVi'.");
                }
                if (!obj.has("questionEn") || obj.optString("questionEn").trim().isEmpty()) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing or has empty 'questionEn'.");
                }

                // Check options
                if (!obj.has("options")) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing required field 'options'.");
                } else {
                    JSONArray options = obj.optJSONArray("options");
                    if (options == null || options.length() != Question.OPTION_COUNT) {
                        errors.add("Question (id=" + obj.optInt("id", i) + ") must have exactly " + Question.OPTION_COUNT + " options.");
                    } else {
                        for (int j = 0; j < options.length(); j++) {
                            String opt = options.optString(j, "");
                            if (opt.trim().isEmpty()) {
                                errors.add("Question (id=" + obj.optInt("id", i) + ") has empty option at index " + j + ".");
                            } else if (!opt.contains("/")) {
                                errors.add("Question (id=" + obj.optInt("id", i) + ") option " + j + " ('" + opt + "') does not match bilingual format 'VI / EN' (missing '/').");
                            }
                        }
                    }
                }

                // Check correctIndex
                if (!obj.has("correctIndex")) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing required field 'correctIndex'.");
                } else {
                    int correctIndex = obj.optInt("correctIndex", -1);
                    if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                        errors.add("Question (id=" + obj.optInt("id", i) + ") has invalid 'correctIndex': " + correctIndex + " (must be 0.." + (Question.OPTION_COUNT - 1) + ").");
                    }
                }

                // Check explanation
                if (!obj.has("explanation") || obj.optString("explanation").trim().isEmpty()) {
                    errors.add("Question (id=" + obj.optInt("id", i) + ") is missing or has empty 'explanation'.");
                }
            }
        } catch (JSONException e) {
            errors.add("Invalid JSON syntax: " + e.getMessage());
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }
}
