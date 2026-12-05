package com.vietanh.bilingualquiz.util;

import com.vietanh.bilingualquiz.model.Question;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Strict JSON question validator for manual forms and file imports. */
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
        return validate(jsonString, null);
    }

    public static ValidationResult validate(String jsonString, Set<Integer> existingDbIds) {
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
                int id = -1;
                if (!obj.has("id")) {
                    errors.add("Question at index " + i + " is missing required field 'id'.");
                } else {
                    id = obj.optInt("id", -1);
                    if (id <= 0) {
                        errors.add("Question at index " + i + " has invalid 'id': " + id);
                    } else if (!seenIds.add(id)) {
                        errors.add("Duplicate question id found in JSON: " + id);
                    } else if (existingDbIds != null && existingDbIds.contains(id)) {
                        errors.add("Question id " + id + " already exists in database.");
                    }
                }

                // Check grade
                if (!obj.has("grade")) {
                    errors.add("Question (id=" + id + ") is missing required field 'grade'.");
                } else {
                    int grade = obj.optInt("grade", -1);
                    if (grade < 1 || grade > 12) {
                        errors.add("Question (id=" + id + ") has invalid 'grade': " + grade + " (must be 1..12).");
                    }
                }

                // Check subject
                if (!obj.has("subject") || obj.optString("subject").trim().isEmpty()) {
                    errors.add("Question (id=" + id + ") is missing or has empty 'subject'.");
                }

                // Check questionVi and questionEn (support both camelCase and snake_case)
                String qVi = obj.has("questionVi") ? obj.optString("questionVi") : obj.optString("question_vi");
                if (qVi.trim().isEmpty()) {
                    errors.add("Question (id=" + id + ") is missing or has empty Vietnamese question ('questionVi' / 'question_vi').");
                }

                String qEn = obj.has("questionEn") ? obj.optString("questionEn") : obj.optString("question_en");
                if (qEn.trim().isEmpty()) {
                    errors.add("Question (id=" + id + ") is missing or has empty English question ('questionEn' / 'question_en').");
                }

                // Check options
                String optionsKey = obj.has("options") ? "options" : (obj.has("optionsVi") ? "optionsVi" : "options_vi");
                if (!obj.has(optionsKey) && !obj.has("options_en")) {
                    errors.add("Question (id=" + id + ") is missing required field 'options'.");
                } else {
                    JSONArray options = obj.optJSONArray(optionsKey);
                    if (options == null || options.length() != Question.OPTION_COUNT) {
                        errors.add("Question (id=" + id + ") must have exactly " + Question.OPTION_COUNT + " options.");
                    } else {
                        for (int j = 0; j < options.length(); j++) {
                            String opt = options.optString(j, "");
                            if (opt.trim().isEmpty()) {
                                errors.add("Question (id=" + id + ") has empty option at index " + j + ".");
                            } else if (!opt.contains("/")) {
                                errors.add("Question (id=" + id + ") option " + j + " ('" + opt + "') does not match bilingual format 'VI / EN' (missing '/').");
                            }
                        }
                    }
                }

                // Check correctIndex (support correctIndex or correct_index)
                String correctKey = obj.has("correctIndex") ? "correctIndex" : "correct_index";
                if (!obj.has(correctKey)) {
                    errors.add("Question (id=" + id + ") is missing required field 'correctIndex'.");
                } else {
                    int correctIndex = obj.optInt(correctKey, -1);
                    if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                        errors.add("Question (id=" + id + ") has invalid 'correctIndex': " + correctIndex + " (must be 0.." + (Question.OPTION_COUNT - 1) + ").");
                    }
                }

                // Check explanation
                String expKey = obj.has("explanation") ? "explanation" : (obj.has("explanationVi") ? "explanationVi" : "explanation_vi");
                if (!obj.has(expKey) || obj.optString(expKey).trim().isEmpty()) {
                    errors.add("Question (id=" + id + ") is missing or has empty 'explanation'.");
                }
            }
        } catch (JSONException e) {
            errors.add("Invalid JSON syntax: " + e.getMessage());
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }
}
