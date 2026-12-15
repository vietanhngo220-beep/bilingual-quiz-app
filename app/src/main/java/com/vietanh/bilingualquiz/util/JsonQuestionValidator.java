package com.vietanh.bilingualquiz.util;

import com.vietanh.bilingualquiz.model.Question;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Strict JSON question validator supporting multiple fallback key naming conventions. */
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

                // Check question Vi and En with fallbacks
                String qVi = getField(obj, "questionVi", "question_vi", "question");
                if (qVi.isEmpty()) {
                    errors.add("Question (id=" + id + ") is missing Vietnamese question text.");
                }

                String qEn = getField(obj, "questionEn", "question_en");
                if (qEn.isEmpty()) {
                    errors.add("Question (id=" + id + ") is missing English question text.");
                }

                // Check options (either single 'options' array of "VI / EN" or separate vi/en arrays)
                if (!obj.has("options") && !obj.has("optionsVi") && !obj.has("options_vi") && !obj.has("optionsEn") && !obj.has("options_en")) {
                    errors.add("Question (id=" + id + ") is missing required field 'options'.");
                } else {
                    JSONArray optArr = obj.optJSONArray("options");
                    JSONArray optViArr = getJsonArray(obj, "optionsVi", "options_vi");
                    JSONArray optEnArr = getJsonArray(obj, "optionsEn", "options_en");

                    if (optArr != null) {
                        if (optArr.length() != Question.OPTION_COUNT) {
                            errors.add("Question (id=" + id + ") must have exactly " + Question.OPTION_COUNT + " options.");
                        } else {
                            for (int j = 0; j < optArr.length(); j++) {
                                String opt = optArr.optString(j, "").trim();
                                if (opt.isEmpty()) {
                                    errors.add("Question (id=" + id + ") has empty option at index " + j + ".");
                                } else if (!opt.contains("/")) {
                                    errors.add("Question (id=" + id + ") option " + j + " ('" + opt + "') does not match bilingual format 'VI / EN' (missing '/').");
                                }
                            }
                        }
                    } else if (optViArr != null && optEnArr != null) {
                        if (optViArr.length() != Question.OPTION_COUNT || optEnArr.length() != Question.OPTION_COUNT) {
                            errors.add("Question (id=" + id + ") must have exactly " + Question.OPTION_COUNT + " options for both VI and EN.");
                        }
                    } else {
                        errors.add("Question (id=" + id + ") has invalid options format.");
                    }
                }

                // Check correctIndex
                if (!obj.has("correctIndex") && !obj.has("correct_index")) {
                    errors.add("Question (id=" + id + ") is missing required field 'correctIndex'.");
                } else {
                    int correctIndex = obj.has("correctIndex") ? obj.optInt("correctIndex", -1) : obj.optInt("correct_index", -1);
                    if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                        errors.add("Question (id=" + id + ") has invalid 'correctIndex': " + correctIndex + " (must be 0.." + (Question.OPTION_COUNT - 1) + ").");
                    }
                }

                // Check explanation (explanation, explanationVi + explanationEn, etc.)
                String expVi = getField(obj, "explanationVi", "explanation_vi");
                String expEn = getField(obj, "explanationEn", "explanation_en");
                String expSingle = getField(obj, "explanation");
                if (expSingle.isEmpty() && (expVi.isEmpty() || expEn.isEmpty())) {
                    errors.add("Question (id=" + id + ") is missing or has empty 'explanation'.");
                }
            }
        } catch (JSONException e) {
            errors.add("Invalid JSON syntax: " + e.getMessage());
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }

    public static String getField(JSONObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k)) {
                String val = obj.optString(k, "").trim();
                if (!val.isEmpty()) return val;
            }
        }
        return "";
    }

    public static JSONArray getJsonArray(JSONObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k)) {
                JSONArray arr = obj.optJSONArray(k);
                if (arr != null) return arr;
            }
        }
        return null;
    }
}
