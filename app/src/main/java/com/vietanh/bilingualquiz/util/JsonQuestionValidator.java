package com.vietanh.bilingualquiz.util;

import com.vietanh.bilingualquiz.model.Question;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Strict JSON question validator supporting legacy bilingual split and full VI/EN error localization.
 */
public class JsonQuestionValidator {


    public static class ValidationResult {
        public final boolean isValid;
        public final List<String> errors;

        public ValidationResult(boolean isValid, List<String> errors) {
            this.isValid = isValid;
            this.errors = errors;
        }
    }

    public static String[] splitLegacyBilingual(String raw) {
        if (raw == null) return new String[]{"", ""};
        String trimmed = raw.trim();
        String[] parts = trimmed.split("\\s+/\\s+", 2);
        if (parts.length == 2) {
            return new String[]{parts[0].trim(), parts[1].trim()};
        } else {
            return new String[]{trimmed, trimmed};
        }
    }

    private static boolean bilingual(String text) {
        return text.trim().split("\\s+/\\s+", 2).length == 2;
    }

    private static String invalidField(JSONObject obj) {
        for (String key : new String[]{"id", "grade", "correctIndex", "correct_index", "is_hidden"}) {
            if (obj.has(key) && !(obj.opt(key) instanceof Integer)) return key;
        }
        if (obj.has("is_hidden") && (obj.optInt("is_hidden") < 0 || obj.optInt("is_hidden") > 1)) return "is_hidden";
        if (obj.has("isHidden") && !(obj.opt("isHidden") instanceof Boolean)) return "isHidden";
        for (String key : new String[]{"subject", "question", "questionVi", "question_vi", "questionEn",
                "question_en", "explanation", "explanationVi", "explanation_vi", "explanationEn",
                "explanation_en", "difficulty"}) {
            if (obj.has(key) && (!(obj.opt(key) instanceof String) || obj.optString(key).trim().isEmpty())) return key;
        }
        for (String key : new String[]{"options", "optionsVi", "optionsEn", "options_vi", "options_en"}) {
            if (!obj.has(key)) continue;
            JSONArray items = obj.optJSONArray(key);
            if (items == null) return key;
            for (int i = 0; i < items.length(); i++) {
                if (!(items.opt(i) instanceof String) || ("options".equals(key) && !bilingual(items.optString(i))))
                    return key + "[" + i + "]";
            }
        }
        for (String key : new String[]{"question", "explanation"}) {
            boolean hasVi = !getField(obj, key + "Vi", key + "_vi").isEmpty();
            boolean hasEn = !getField(obj, key + "En", key + "_en").isEmpty();
            if (hasVi != hasEn || (!hasVi && !bilingual(getField(obj, key)))) return key + " (VI/EN)";
        }
        return null;
    }

    public static ValidationResult validate(String jsonString) {
        return validate(jsonString, null, true);
    }

    public static ValidationResult validate(String jsonString, Set<Integer> existingDbIds) {
        return validate(jsonString, existingDbIds, true);
    }

    public static ValidationResult validate(String jsonString, Set<Integer> existingDbIds, boolean vietnamese) {
        List<String> errors = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();

        try {
            JSONObject root = new JSONObject(jsonString);
            if (!root.has("questions")) {
                errors.add(vietnamese ? "File JSON thiếu mảng gốc 'questions'." : "Missing root 'questions' array.");
                return new ValidationResult(false, errors);
            }

            JSONArray questions = root.getJSONArray("questions");
            for (int i = 0; i < questions.length(); i++) {
                JSONObject obj = questions.optJSONObject(i);
                if (obj == null) {
                    errors.add(vietnamese ? "Câu hỏi tại vị trí thứ " + (i + 1) + " không phải là một đối tượng JSON hợp lệ."
                            : "Question at position " + (i + 1) + " is not a valid JSON object.");
                    continue;
                }

                String invalid = invalidField(obj);
                if (invalid != null) {
                    errors.add((vietnamese ? "Câu thứ " : "Question #") + (i + 1)
                            + (vietnamese ? " thiếu hoặc sai định dạng trường " : " missing or invalid field ") + invalid);
                    continue;
                }
                // Check id
                int id = -1;
                if (!obj.has("id")) {
                    errors.add(vietnamese ? "Câu hỏi tại vị trí thứ " + (i + 1) + " thiếu trường 'id' bắt buộc."
                            : "Question at position " + (i + 1) + " is missing required field 'id'.");
                } else {
                    id = obj.optInt("id", -1);
                    if (id <= 0) {
                        errors.add(vietnamese ? "Câu hỏi tại vị trí thứ " + (i + 1) + " có 'id' không hợp lệ: " + id
                                : "Question at position " + (i + 1) + " has invalid 'id': " + id);
                    } else if (!seenIds.add(id)) {
                        errors.add(vietnamese ? "Trùng ID trong file JSON: câu hỏi ID " + id + " xuất hiện nhiều lần."
                                : "Duplicate ID in JSON file: question ID " + id + " appears multiple times.");
                    } else if (existingDbIds != null && existingDbIds.contains(id)) {
                        errors.add(vietnamese ? "Trùng ID: câu hỏi có ID " + id + " đã tồn tại trong cơ sở dữ liệu."
                                : "Duplicate ID: question with ID " + id + " already exists in database.");
                    }
                }

                // Check grade
                if (!obj.has("grade")) {
                    errors.add(vietnamese ? "Câu ID " + id + ": thiếu trường 'grade' bắt buộc."
                            : "Question ID " + id + ": missing required field 'grade'.");
                } else {
                    int grade = obj.optInt("grade", -1);
                    if (grade < 1 || grade > 12) {
                        errors.add(vietnamese ? "Câu ID " + id + ": khối lớp 'grade' không hợp lệ (" + grade + "). Phải từ 1 đến 12."
                                : "Question ID " + id + ": invalid 'grade' (" + grade + "). Must be 1..12.");
                    }
                }

                // Check subject
                if (!obj.has("subject") || obj.optString("subject").trim().isEmpty()) {
                    errors.add(vietnamese ? "Câu ID " + id + ": thiếu hoặc để trống môn học/chủ đề 'subject'."
                            : "Question ID " + id + ": missing or empty 'subject'.");
                }


                // Check options (support optionsVi/optionsEn or options)
                JSONArray optViArr = getJsonArray(obj, "optionsVi", "options_vi");
                JSONArray optEnArr = getJsonArray(obj, "optionsEn", "options_en");
                JSONArray optArr = getJsonArray(obj, "options");

                if (optViArr != null || optEnArr != null) {
                    if (optViArr == null) {
                        errors.add(vietnamese ? "Câu ID " + id + ": thiếu mảng đáp án tiếng Việt 'optionsVi'."
                                : "Question ID " + id + ": missing Vietnamese options array 'optionsVi'.");
                    } else if (optViArr.length() != Question.OPTION_COUNT) {
                        errors.add(vietnamese ? "Câu ID " + id + ": mảng đáp án tiếng Việt 'optionsVi' phải có đúng " + Question.OPTION_COUNT + " phần tử."
                                : "Question ID " + id + ": 'optionsVi' array must have exactly " + Question.OPTION_COUNT + " elements.");
                    } else {
                        for (int j = 0; j < optViArr.length(); j++) {
                            if (optViArr.isNull(j) || optViArr.optString(j, "").trim().isEmpty()) {
                                errors.add(vietnamese ? "Câu ID " + id + ": Đáp án tiếng Việt thứ " + (j + 1) + " không được để trống."
                                        : "Question ID " + id + ": Vietnamese option " + (j + 1) + " cannot be empty.");
                            }
                        }
                    }

                    if (optEnArr == null) {
                        errors.add(vietnamese ? "Câu ID " + id + ": thiếu mảng đáp án tiếng Anh 'optionsEn'."
                                : "Question ID " + id + ": missing English options array 'optionsEn'.");
                    } else if (optEnArr.length() != Question.OPTION_COUNT) {
                        errors.add(vietnamese ? "Câu ID " + id + ": mảng đáp án tiếng Anh 'optionsEn' phải có đúng " + Question.OPTION_COUNT + " phần tử."
                                : "Question ID " + id + ": 'optionsEn' array must have exactly " + Question.OPTION_COUNT + " elements.");
                    } else {
                        for (int j = 0; j < optEnArr.length(); j++) {
                            if (optEnArr.isNull(j) || optEnArr.optString(j, "").trim().isEmpty()) {
                                errors.add(vietnamese ? "Câu ID " + id + ": Đáp án tiếng Anh thứ " + (j + 1) + " không được để trống."
                                        : "Question ID " + id + ": English option " + (j + 1) + " cannot be empty.");
                            }
                        }
                    }
                } else if (optArr != null) {
                    if (optArr.length() != Question.OPTION_COUNT) {
                        errors.add(vietnamese ? "Câu ID " + id + ": mảng đáp án 'options' phải có đúng " + Question.OPTION_COUNT + " phần tử."
                                : "Question ID " + id + ": 'options' array must have exactly " + Question.OPTION_COUNT + " elements.");
                    } else {
                        for (int j = 0; j < optArr.length(); j++) {
                            if (optArr.isNull(j) || optArr.optString(j, "").trim().isEmpty()) {
                                errors.add(vietnamese ? "Câu ID " + id + ": Đáp án thứ " + (j + 1) + " không được để trống."
                                        : "Question ID " + id + ": Option " + (j + 1) + " cannot be empty.");
                            }
                        }
                    }
                } else {
                    errors.add(vietnamese ? "Câu ID " + id + ": thiếu các mảng đáp án bắt buộc ('options' hoặc 'optionsVi'/'optionsEn')."
                            : "Question ID " + id + ": missing required options fields ('options' or 'optionsVi'/'optionsEn').");
                }

                // Check correctIndex
                if (!obj.has("correctIndex") && !obj.has("correct_index")) {
                    errors.add(vietnamese ? "Câu ID " + id + ": thiếu trường chỉ số đáp án đúng 'correctIndex'."
                            : "Question ID " + id + ": missing required field 'correctIndex'.");
                } else {
                    int correctIndex = obj.has("correctIndex") ? obj.optInt("correctIndex", -1) : obj.optInt("correct_index", -1);
                    if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                        errors.add(vietnamese ? "Câu ID " + id + ": 'correctIndex' không hợp lệ (" + correctIndex + "). Phải từ 0 đến " + (Question.OPTION_COUNT - 1) + "."
                                : "Question ID " + id + ": invalid 'correctIndex' (" + correctIndex + "). Must be 0.." + (Question.OPTION_COUNT - 1) + ".");
                    }
                }


                // Optional difficulty check
                if (obj.has("difficulty") && !obj.isNull("difficulty")) {
                    String diff = obj.optString("difficulty", "").trim().toLowerCase(java.util.Locale.ROOT);
                    if (!diff.isEmpty() && !diff.equals("easy") && !diff.equals("medium") && !diff.equals("hard") &&
                            !diff.equals("de") && !diff.equals("dễ") && !diff.equals("kho") && !diff.equals("khó") &&
                            !diff.equals("trung bình") && !diff.equals("tb")) {
                        errors.add(vietnamese ? "Câu ID " + id + ": độ khó 'difficulty' không hợp lệ (" + diff + "). Phải là 'easy', 'medium', hoặc 'hard'."
                                : "Question ID " + id + ": invalid 'difficulty' (" + diff + "). Must be 'easy', 'medium', or 'hard'.");
                    }
                }
            }
        } catch (JSONException e) {
            errors.add(vietnamese ? "Cú pháp file JSON không hợp lệ: " + e.getMessage()
                    : "Invalid JSON syntax: " + e.getMessage());
        }

        return new ValidationResult(errors.isEmpty(), errors);
    }

    public static String getField(JSONObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                String val = obj.optString(k, "").trim();
                if (!val.isEmpty()) return val;
            }
        }
        return "";
    }

    public static JSONArray getJsonArray(JSONObject obj, String... keys) {
        for (String k : keys) {
            if (obj.has(k) && !obj.isNull(k)) {
                JSONArray arr = obj.optJSONArray(k);
                if (arr != null) return arr;
            }
        }
        return null;
    }
}
