package com.vietanh.bilingualquiz.ui;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import com.vietanh.bilingualquiz.LanguageSettings;
import com.vietanh.bilingualquiz.data.QuestionRepository;
import com.vietanh.bilingualquiz.model.Question;

import java.util.List;

public class QuestionFormActivity extends Activity {
    private QuestionRepository repository;
    private int editQuestionId = -1;

    private EditText idInput, gradeInput, subjectInput, qViInput, qEnInput;
    private EditText optVi1, optVi2, optVi3, optVi4;
    private EditText optEn1, optEn2, optEn3, optEn4;
    private EditText correctIndexInput, expViInput, expEnInput;
    private Spinner diffSpinner;
    private CheckBox hiddenCheck;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!AdminDashboardActivity.isUnlocked()) {
            finish();
            return;
        }
        repository = new QuestionRepository(this);

        editQuestionId = getIntent().getIntExtra("questionId", -1);

        boolean vi = LanguageSettings.isVietnamese(this);
        boolean isEdit = editQuestionId != -1;
        String title = isEdit ? (vi ? "Sửa câu hỏi" : "Edit Question") : (vi ? "Thêm câu hỏi mới" : "Add New Question");

        LinearLayout screen = AppUi.screen(this, title, true);

        idInput = addField(screen, vi ? "ID (số nguyên dương):" : "ID (positive integer):", InputType.TYPE_CLASS_NUMBER);
        gradeInput = addField(screen, vi ? "Khối lớp (1 - 12):" : "Grade (1 - 12):", InputType.TYPE_CLASS_NUMBER);
        subjectInput = addField(screen, vi ? "Môn học / Chủ đề:" : "Subject / Topic:", InputType.TYPE_CLASS_TEXT);

        // Difficulty Spinner
        AppUi.add(screen, AppUi.text(this, vi ? "Độ khó câu hỏi:" : "Difficulty Level:", 14, AppUi.MUTED, false), 8);
        diffSpinner = new Spinner(this);
        String[] diffLabels = vi ? new String[]{"Dễ (Easy)", "Trung bình (Medium)", "Khó (Hard)"}
                                 : new String[]{"Easy", "Medium", "Hard"};
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, diffLabels);
        diffSpinner.setAdapter(spinnerAdapter);
        diffSpinner.setBackground(AppUi.background(this, AppUi.SURFACE, 12));
        diffSpinner.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12));
        AppUi.add(screen, diffSpinner, 4);

        qViInput = addField(screen, vi ? "Nội dung câu hỏi (VI):" : "Question (VI):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        qEnInput = addField(screen, vi ? "Nội dung câu hỏi (EN):" : "Question (EN):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        AppUi.add(screen, AppUi.text(this, vi ? "4 Lựa chọn Tiếng Việt (A, B, C, D):" : "4 Vietnamese Options (A, B, C, D):", 15, AppUi.BLUE, true), 12);
        optVi1 = addField(screen, vi ? "Đáp án A (VI):" : "Option A (VI):", InputType.TYPE_CLASS_TEXT);
        optVi2 = addField(screen, vi ? "Đáp án B (VI):" : "Option B (VI):", InputType.TYPE_CLASS_TEXT);
        optVi3 = addField(screen, vi ? "Đáp án C (VI):" : "Option C (VI):", InputType.TYPE_CLASS_TEXT);
        optVi4 = addField(screen, vi ? "Đáp án D (VI):" : "Option D (VI):", InputType.TYPE_CLASS_TEXT);

        AppUi.add(screen, AppUi.text(this, vi ? "4 Lựa chọn Tiếng Anh (A, B, C, D):" : "4 English Options (A, B, C, D):", 15, AppUi.BLUE, true), 12);
        optEn1 = addField(screen, vi ? "Đáp án A (EN):" : "Option A (EN):", InputType.TYPE_CLASS_TEXT);
        optEn2 = addField(screen, vi ? "Đáp án B (EN):" : "Option B (EN):", InputType.TYPE_CLASS_TEXT);
        optEn3 = addField(screen, vi ? "Đáp án C (EN):" : "Option C (EN):", InputType.TYPE_CLASS_TEXT);
        optEn4 = addField(screen, vi ? "Đáp án D (EN):" : "Option D (EN):", InputType.TYPE_CLASS_TEXT);

        correctIndexInput = addField(screen, vi ? "Chỉ số đáp án đúng (0, 1, 2 hoặc 3):" : "Correct Option Index (0, 1, 2 or 3):", InputType.TYPE_CLASS_NUMBER);
        expViInput = addField(screen, vi ? "Giải thích (VI):" : "Explanation (VI):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        expEnInput = addField(screen, vi ? "Giải thích (EN):" : "Explanation (EN):", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

        hiddenCheck = new CheckBox(this);
        hiddenCheck.setText(vi ? "Ẩn câu hỏi" : "Hide Question");
        hiddenCheck.setTextColor(AppUi.TEXT);
        AppUi.add(screen, hiddenCheck, 12);

        if (isEdit) {
            loadQuestionData(editQuestionId);
        } else {
            idInput.setText(String.valueOf(repository.getNextAvailableId()));
            gradeInput.setText("8");
            subjectInput.setHint(vi ? "Ví dụ: Toán" : "Example: Math");
            diffSpinner.setSelection(1); // Medium default
            correctIndexInput.setText("0");
        }

        Button saveBtn = AppUi.button(this, vi ? "Lưu câu hỏi" : "Save Question", true);
        saveBtn.setOnClickListener(v -> saveQuestion());
        AppUi.add(screen, saveBtn, 24);
    }

    private EditText addField(LinearLayout parent, String label, int inputType) {
        AppUi.add(parent, AppUi.text(this, label, 14, AppUi.MUTED, false), 8);
        EditText editText = new EditText(this);
        editText.setInputType(inputType);
        editText.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12), AppUi.dp(this, 12));
        editText.setBackground(AppUi.background(this, AppUi.SURFACE, 12));
        AppUi.add(parent, editText, 4);
        return editText;
    }

    private void loadQuestionData(int id) {
        List<Question> list = repository.getAllQuestions(0);
        for (Question q : list) {
            if (q != null && q.id == id) {
                idInput.setText(String.valueOf(q.id));
                idInput.setEnabled(false);
                gradeInput.setText(String.valueOf(q.grade));
                subjectInput.setText(q.subject != null ? q.subject : "");

                String normDiff = Question.normalizeDifficulty(q.difficulty);
                if ("easy".equals(normDiff)) {
                    diffSpinner.setSelection(0);
                } else if ("hard".equals(normDiff)) {
                    diffSpinner.setSelection(2);
                } else {
                    diffSpinner.setSelection(1);
                }

                qViInput.setText(q.questionVi != null ? q.questionVi : "");
                qEnInput.setText(q.questionEn != null ? q.questionEn : "");

                if (q.optionsVi != null && q.optionsVi.length >= 4) {
                    optVi1.setText(q.optionsVi[0] != null ? q.optionsVi[0] : "");
                    optVi2.setText(q.optionsVi[1] != null ? q.optionsVi[1] : "");
                    optVi3.setText(q.optionsVi[2] != null ? q.optionsVi[2] : "");
                    optVi4.setText(q.optionsVi[3] != null ? q.optionsVi[3] : "");
                }
                if (q.optionsEn != null && q.optionsEn.length >= 4) {
                    optEn1.setText(q.optionsEn[0] != null ? q.optionsEn[0] : "");
                    optEn2.setText(q.optionsEn[1] != null ? q.optionsEn[1] : "");
                    optEn3.setText(q.optionsEn[2] != null ? q.optionsEn[2] : "");
                    optEn4.setText(q.optionsEn[3] != null ? q.optionsEn[3] : "");
                }

                correctIndexInput.setText(String.valueOf(q.correctIndex));
                expViInput.setText(q.explanationVi != null ? q.explanationVi : "");
                expEnInput.setText(q.explanationEn != null ? q.explanationEn : "");
                hiddenCheck.setChecked(q.isHidden);
                break;
            }
        }
    }

    private void saveQuestion() {
        boolean vi = LanguageSettings.isVietnamese(this);
        try {
            int id = Integer.parseInt(idInput.getText().toString().trim());
            if (id <= 0) {
                Toast.makeText(this, vi ? "ID phải là số nguyên dương (> 0)." : "ID must be a positive integer (> 0).", Toast.LENGTH_SHORT).show();
                return;
            }

            int grade = Integer.parseInt(gradeInput.getText().toString().trim());
            String subject = subjectInput.getText().toString().trim();

            int diffPos = diffSpinner.getSelectedItemPosition();
            String difficulty = "medium";
            if (diffPos == 0) difficulty = "easy";
            else if (diffPos == 2) difficulty = "hard";

            String qVi = qViInput.getText().toString().trim();
            String qEn = qEnInput.getText().toString().trim();

            String oVi1 = optVi1.getText().toString().trim();
            String oVi2 = optVi2.getText().toString().trim();
            String oVi3 = optVi3.getText().toString().trim();
            String oVi4 = optVi4.getText().toString().trim();

            String oEn1 = optEn1.getText().toString().trim();
            String oEn2 = optEn2.getText().toString().trim();
            String oEn3 = optEn3.getText().toString().trim();
            String oEn4 = optEn4.getText().toString().trim();

            int correctIndex = Integer.parseInt(correctIndexInput.getText().toString().trim());
            String expVi = expViInput.getText().toString().trim();
            String expEn = expEnInput.getText().toString().trim();
            boolean isHidden = hiddenCheck.isChecked();

            if (grade < 1 || grade > 12) {
                Toast.makeText(this, vi ? "Khối lớp phải từ 1 đến 12." : "Grade must be between 1 and 12.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (qVi.isEmpty() || qEn.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập đầy đủ nội dung câu hỏi và môn học." : "Please fill in subject and question text.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (oVi1.isEmpty() || oVi2.isEmpty() || oVi3.isEmpty() || oVi4.isEmpty() ||
                oEn1.isEmpty() || oEn2.isEmpty() || oEn3.isEmpty() || oEn4.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập đủ 4 lựa chọn tiếng Việt và tiếng Anh." : "Please enter all 4 options for both VI and EN.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (correctIndex < 0 || correctIndex >= Question.OPTION_COUNT) {
                Toast.makeText(this, vi ? "Chỉ số đáp án đúng phải từ 0 đến 3." : "Correct option index must be 0..3.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (expVi.isEmpty() || expEn.isEmpty()) {
                Toast.makeText(this, vi ? "Vui lòng nhập phần giải thích tiếng Việt và tiếng Anh." : "Please enter explanation for both VI and EN.", Toast.LENGTH_SHORT).show();
                return;
            }

            Question q = new Question(id, grade, subject, qVi, qEn,
                    new String[]{oVi1, oVi2, oVi3, oVi4},
                    new String[]{oEn1, oEn2, oEn3, oEn4},
                    correctIndex, expVi, expEn, difficulty, isHidden);

            boolean success;
            if (editQuestionId != -1) {
                success = repository.updateQuestion(q);
            } else {
                success = repository.insertQuestion(q);
            }

            if (success) {
                Toast.makeText(this, vi ? "Lưu câu hỏi thành công!" : "Question saved successfully!", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, vi ? "Lỗi: ID có thể đã tồn tại." : "Error: ID may already exist.", Toast.LENGTH_SHORT).show();
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, vi ? "Vui lòng nhập số hợp lệ cho ID, Lớp và Chỉ số đáp án đúng." : "Please enter valid numbers for ID, Grade, and Correct Option Index.", Toast.LENGTH_SHORT).show();
        }
    }
}
